/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderService.java
 * Business rules for orders:
 *  - the customer must exist (Role 3's CustomerService)
 *  - every product must have enough stock, or the whole order is rejected (409)
 *    and no stock is touched
 *  - stock is reduced with Role 2's ProductService.decreaseStock() and put back
 *    with increaseStock() when an order is cancelled
 *  - the total is worked out from each product's current price
 *  - the status only moves PLACED -> PROCESSING -> SHIPPED -> DELIVERED,
 *    or to CANCELLED from PLACED / PROCESSING
 */
package com.marketplace.ms1.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.exception.InsufficientStockException;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.repository.OrderRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final CustomerService customerService;

    public OrderService(OrderRepository orderRepository,
                        ProductService productService,
                        CustomerService customerService) {
        this.orderRepository = orderRepository;
        this.productService = productService;
        this.customerService = customerService;
    }

    // ---------- Reading orders ----------

    /** Every order, newest first. */
    public Flux<Order> getAllOrders() {
        return orderRepository.findAllByOrderByOrderDateDesc();
    }

    /** One order, or 404 if it doesn't exist. */
    public Mono<Order> getOrderById(String id) {
        return orderRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found with id: " + id)));
    }

    /** A customer's order history, newest first (404 if the customer doesn't exist). */
    public Flux<Order> getOrdersByCustomer(String customerId) {
        return customerService.getCustomerById(customerId)
                .thenMany(orderRepository.findByCustomerIdOrderByOrderDateDesc(customerId));
    }

    /** All orders in one status. */
    public Flux<Order> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status);
    }

    // ---------- Placing an order ----------

    /**
     * Places an order. Checks the customer and every product's stock first,
     * so if anything is wrong nothing is changed. Then reduces each product's
     * stock, copies its name and price into the order, works out the total
     * and saves the order as PLACED.
     */
    public Mono<Order> placeOrder(Order request) {
        List<OrderItem> items;
        try {
            items = combineItems(request.getItems());
        } catch (ResponseStatusException e) {
            return Mono.error(e);
        }

        return customerService.getCustomerById(request.getCustomerId())
                .flatMap(customer -> checkAllStock(items)
                        .then(reduceStock(items))
                        .flatMap(pricedItems -> {
                            Order order = new Order();
                            order.setCustomerId(customer.getId());
                            order.setItems(pricedItems);
                            order.setTotalAmount(totalOf(pricedItems));
                            order.setOrderDate(LocalDateTime.now());
                            order.setShippingAddress(StringUtils.hasText(request.getShippingAddress())
                                    ? request.getShippingAddress().trim()
                                    : customer.getShippingAddress() + ", " + customer.getCity());
                            order.moveTo(OrderStatus.PLACED);
                            return orderRepository.save(order);
                        }));
    }

    // ---------- Changing an order ----------

    /**
     * Moves an order to a new status. Only forward moves are allowed
     * (and cancelling from PLACED or PROCESSING); anything else is a 400.
     * Cancelling puts the stock back.
     */
    public Mono<Order> updateStatus(String id, OrderStatus newStatus) {
        if (newStatus == null) {
            return Mono.error(badRequest("Status is required"));
        }
        if (newStatus == OrderStatus.CANCELLED) {
            return cancelOrder(id);
        }
        return getOrderById(id)
                .flatMap(order -> {
                    if (!order.getStatus().canMoveTo(newStatus)) {
                        return Mono.error(badRequest("An order can't move from "
                                + order.getStatus() + " to " + newStatus));
                    }
                    order.moveTo(newStatus);
                    return orderRepository.save(order);
                });
    }

    /**
     * Cancels an order that hasn't shipped yet and puts every item's stock back.
     * Shipped, delivered or already-cancelled orders can't be cancelled (400).
     */
    public Mono<Order> cancelOrder(String id) {
        return getOrderById(id)
                .flatMap(order -> {
                    if (!order.getStatus().canMoveTo(OrderStatus.CANCELLED)) {
                        return Mono.error(badRequest("A " + order.getStatus()
                                + " order can't be cancelled"));
                    }
                    return Flux.fromIterable(order.getItems())
                            .concatMap(item -> productService.increaseStock(
                                    item.getProductId(), item.getQuantity())
                                    // a deleted product can't be restocked; cancel anyway
                                    .onErrorResume(ResponseStatusException.class, e -> Mono.empty()))
                            .then(Mono.defer(() -> {
                                order.moveTo(OrderStatus.CANCELLED);
                                return orderRepository.save(order);
                            }));
                });
    }

    /** Changes the shipping address, only while the order is still PLACED. */
    public Mono<Order> updateShippingAddress(String id, String shippingAddress) {
        if (!StringUtils.hasText(shippingAddress)) {
            return Mono.error(badRequest("Shipping address is required"));
        }
        return getOrderById(id)
                .flatMap(order -> {
                    if (order.getStatus() != OrderStatus.PLACED) {
                        return Mono.error(badRequest(
                                "The address can only be changed before the order is processed"));
                    }
                    order.setShippingAddress(shippingAddress.trim());
                    return orderRepository.save(order);
                });
    }

    /**
     * Deletes an order record. Only finished orders (DELIVERED or CANCELLED)
     * can be deleted, so stock is never left out of step (409 otherwise).
     */
    public Mono<Void> deleteOrder(String id) {
        return getOrderById(id)
                .flatMap(order -> {
                    if (!order.getStatus().isFinal()) {
                        return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT,
                                "Only delivered or cancelled orders can be deleted. Cancel it first."));
                    }
                    return orderRepository.delete(order);
                });
    }

    // ---------- Helpers ----------

    /**
     * Validates the requested items and merges repeated products into one line,
     * e.g. 2 + 1 of the same lamp becomes 3.
     */
    List<OrderItem> combineItems(List<OrderItem> requested) {
        if (requested == null || requested.isEmpty()) {
            throw badRequest("An order needs at least one product");
        }
        Map<String, Integer> quantities = new LinkedHashMap<>();
        for (OrderItem item : requested) {
            if (item == null || !StringUtils.hasText(item.getProductId())) {
                throw badRequest("Every item needs a product");
            }
            if (item.getQuantity() == null || item.getQuantity() < 1) {
                throw badRequest("Quantity must be at least 1");
            }
            quantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        List<OrderItem> combined = new ArrayList<>();
        quantities.forEach((productId, quantity) -> combined.add(new OrderItem(productId, quantity)));
        return combined;
    }

    /** Fails with 404 or 409 if any product is missing, discontinued or short on stock. */
    private Mono<Void> checkAllStock(List<OrderItem> items) {
        return Flux.fromIterable(items)
                .concatMap(item -> productService.getProductById(item.getProductId())
                        .flatMap(product -> {
                            if (product.getStatus() == ProductStatus.DISCONTINUED) {
                                return Mono.error(new InsufficientStockException(
                                        "'" + product.getName() + "' is discontinued and can't be ordered"));
                            }
                            if (product.getQuantity() < item.getQuantity()) {
                                return Mono.error(new InsufficientStockException(
                                        product.getName(), item.getQuantity(), product.getQuantity()));
                            }
                            return Mono.just(product);
                        }))
                .then();
    }

    /** Reduces each product's stock and copies its name and current price into the item. */
    private Mono<List<OrderItem>> reduceStock(List<OrderItem> items) {
        return Flux.fromIterable(items)
                .concatMap(item -> productService.decreaseStock(item.getProductId(), item.getQuantity())
                        .map(product -> {
                            item.setProductName(product.getName());
                            item.setUnitPrice(product.getPrice());
                            return item;
                        }))
                .collectList();
    }

    /** Sum of every line, rounded to cents. */
    private double totalOf(List<OrderItem> items) {
        double total = items.stream().mapToDouble(OrderItem::getLineTotal).sum();
        return Math.round(total * 100.0) / 100.0;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
