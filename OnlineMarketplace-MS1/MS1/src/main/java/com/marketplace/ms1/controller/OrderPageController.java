/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderPageController.java
 * Thymeleaf pages for orders in Microservice 1:
 *
 *   GET  /orders                   order history (?customerId= and ?status= to filter)
 *   GET  /orders/new               place-order form: pick a customer and product quantities
 *   POST /orders/place             place the order
 *   GET  /orders/{id}              order details with the status timeline
 *   POST /orders/{id}/status       move to the next status
 *   POST /orders/{id}/cancel       cancel and put the stock back
 *   POST /orders/{id}/address      change the shipping address
 *   POST /orders/delete/{id}       delete a delivered or cancelled order
 *
 * In WebFlux, @RequestParam only reads the URL, so submitted forms are
 * read from the request's form data.
 */
package com.marketplace.ms1.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.service.CustomerService;
import com.marketplace.ms1.service.OrderService;
import com.marketplace.ms1.service.ProductService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/orders")
public class OrderPageController {

    private final OrderService orderService;
    private final CustomerService customerService;
    private final ProductService productService;

    public OrderPageController(OrderService orderService,
                               CustomerService customerService,
                               ProductService productService) {
        this.orderService = orderService;
        this.customerService = customerService;
        this.productService = productService;
    }

    /** Order history. Filters by customer and/or status when given. */
    @GetMapping
    public Mono<String> showOrders(@RequestParam(required = false) String customerId,
                                   @RequestParam(required = false) OrderStatus status,
                                   Model model) {
        Flux<Order> orders = StringUtils.hasText(customerId)
                ? orderService.getOrdersByCustomer(customerId)
                : orderService.getAllOrders();
        if (status != null) {
            orders = orders.filter(order -> order.getStatus() == status);
        }

        model.addAttribute("selectedCustomerId", customerId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", OrderStatus.values());

        return Mono.zip(orders.collectList(), customerService.getAllCustomers().collectList())
                .map(result -> {
                    model.addAttribute("orders", result.getT1());
                    model.addAttribute("customers", result.getT2());
                    model.addAttribute("customerNames", customerNameMap(result.getT2()));
                    return "orders";
                })
                .onErrorResume(ResponseStatusException.class, error -> {
                    model.addAttribute("errorMessage", error.getReason());
                    model.addAttribute("orders", List.of());
                    return customerService.getAllCustomers().collectList()
                            .map(customers -> {
                                model.addAttribute("customers", customers);
                                model.addAttribute("customerNames", customerNameMap(customers));
                                return "orders";
                            });
                });
    }

    /** The place-order form. */
    @GetMapping("/new")
    public Mono<String> showOrderForm(@RequestParam(required = false) String customerId, Model model) {
        model.addAttribute("selectedCustomerId", customerId);
        model.addAttribute("quantities", Map.of());
        model.addAttribute("shippingAddress", "");
        return addFormOptions(model).thenReturn("order-form");
    }

    /**
     * Places the order from the form. Each product row is a field named
     * qty_<productId>; rows left at 0 are skipped.
     */
    @PostMapping("/place")
    public Mono<String> placeOrder(ServerWebExchange exchange, Model model) {
        return exchange.getFormData().flatMap(form -> {
            String customerId = form.getFirst("customerId");
            String shippingAddress = form.getFirst("shippingAddress");
            Map<String, Integer> quantities = readQuantities(form);

            List<OrderItem> items = new ArrayList<>();
            quantities.forEach((productId, quantity) -> {
                if (quantity > 0) {
                    items.add(new OrderItem(productId, quantity));
                }
            });

            if (!StringUtils.hasText(customerId)) {
                return showFormWithError("Please choose a customer", customerId, shippingAddress, quantities, model);
            }
            if (items.isEmpty()) {
                return showFormWithError("Please enter a quantity for at least one product",
                        customerId, shippingAddress, quantities, model);
            }

            return orderService.placeOrder(new Order(customerId, items, shippingAddress))
                    .map(order -> "redirect:/orders/" + order.getId() + "?placed")
                    .onErrorResume(ResponseStatusException.class, error ->
                            showFormWithError(error.getReason(), customerId, shippingAddress, quantities, model));
        });
    }

    /** One order's details, items, status timeline and actions. */
    @GetMapping("/{id}")
    public Mono<String> showOrderDetails(@PathVariable String id,
                                         ServerWebExchange exchange,
                                         Model model) {
        if (exchange.getRequest().getQueryParams().containsKey("placed")) {
            model.addAttribute("successMessage", "Order placed successfully.");
        }
        return orderService.getOrderById(id)
                .flatMap(order -> customerService.getCustomerById(order.getCustomerId())
                        .map(customer -> customer.getFirstName() + " " + customer.getLastName())
                        .onErrorReturn("Unknown customer")
                        .map(customerName -> {
                            model.addAttribute("order", order);
                            model.addAttribute("customerName", customerName);
                            model.addAttribute("nextStatuses", nextStatuses(order.getStatus()));
                            model.addAttribute("canCancel", order.getStatus().canMoveTo(OrderStatus.CANCELLED));
                            return "order-details";
                        }));
    }

    /** Moves the order to the chosen status. */
    @PostMapping("/{id}/status")
    public Mono<String> updateStatus(@PathVariable String id, ServerWebExchange exchange, Model model) {
        return exchange.getFormData().flatMap(form -> {
            OrderStatus status;
            try {
                status = OrderStatus.valueOf(form.getFirst("status"));
            } catch (IllegalArgumentException | NullPointerException e) {
                return showDetailsWithError(id, "Please choose a valid status", exchange, model);
            }
            return orderService.updateStatus(id, status)
                    .thenReturn("redirect:/orders/" + id)
                    .onErrorResume(ResponseStatusException.class,
                            error -> showDetailsWithError(id, error.getReason(), exchange, model));
        });
    }

    /** Cancels the order and puts its stock back. */
    @PostMapping("/{id}/cancel")
    public Mono<String> cancelOrder(@PathVariable String id, ServerWebExchange exchange, Model model) {
        return orderService.cancelOrder(id)
                .thenReturn("redirect:/orders/" + id)
                .onErrorResume(ResponseStatusException.class,
                        error -> showDetailsWithError(id, error.getReason(), exchange, model));
    }

    /** Changes the shipping address (only while PLACED). */
    @PostMapping("/{id}/address")
    public Mono<String> updateAddress(@PathVariable String id, ServerWebExchange exchange, Model model) {
        return exchange.getFormData().flatMap(form ->
                orderService.updateShippingAddress(id, form.getFirst("shippingAddress"))
                        .thenReturn("redirect:/orders/" + id)
                        .onErrorResume(ResponseStatusException.class,
                                error -> showDetailsWithError(id, error.getReason(), exchange, model)));
    }

    /** Deletes a finished order and goes back to the list. */
    @PostMapping("/delete/{id}")
    public Mono<String> deleteOrder(@PathVariable String id, ServerWebExchange exchange, Model model) {
        return orderService.deleteOrder(id)
                .thenReturn("redirect:/orders")
                .onErrorResume(ResponseStatusException.class,
                        error -> showDetailsWithError(id, error.getReason(), exchange, model));
    }

    // ---------- Helpers ----------

    /** Customers and orderable products for the place-order form. */
    private Mono<Void> addFormOptions(Model model) {
        return Mono.zip(
                        customerService.getAllCustomers().collectList(),
                        productService.getAllProducts()
                                .filter(p -> p.getStatus() != ProductStatus.DISCONTINUED)
                                .collectList())
                .doOnNext(result -> {
                    model.addAttribute("customers", result.getT1());
                    model.addAttribute("products", result.getT2());
                })
                .then();
    }

    /** Re-shows the form with an error and what the user had entered. */
    private Mono<String> showFormWithError(String message, String customerId, String shippingAddress,
                                           Map<String, Integer> quantities, Model model) {
        model.addAttribute("errorMessage", message);
        model.addAttribute("selectedCustomerId", customerId);
        model.addAttribute("shippingAddress", shippingAddress == null ? "" : shippingAddress);
        model.addAttribute("quantities", quantities);
        return addFormOptions(model).thenReturn("order-form");
    }

    private Mono<String> showDetailsWithError(String id, String message,
                                              ServerWebExchange exchange, Model model) {
        model.addAttribute("errorMessage", message);
        return showOrderDetails(id, exchange, model);
    }

    /** Reads every qty_<productId> field; blank or invalid numbers count as 0. */
    private Map<String, Integer> readQuantities(MultiValueMap<String, String> form) {
        Map<String, Integer> quantities = new HashMap<>();
        form.forEach((key, values) -> {
            if (key.startsWith("qty_") && values != null && !values.isEmpty()) {
                int quantity = 0;
                try {
                    quantity = Integer.parseInt(values.get(0).trim());
                } catch (NumberFormatException e) {
                    quantity = 0;
                }
                quantities.put(key.substring(4), Math.max(quantity, 0));
            }
        });
        return quantities;
    }

    /** The statuses an order can move to next, not counting cancel. */
    private List<OrderStatus> nextStatuses(OrderStatus current) {
        List<OrderStatus> next = new ArrayList<>();
        for (OrderStatus status : OrderStatus.values()) {
            if (status != OrderStatus.CANCELLED && current.canMoveTo(status)) {
                next.add(status);
            }
        }
        return next;
    }

    private Map<String, String> customerNameMap(List<Customer> customers) {
        Map<String, String> names = new HashMap<>();
        for (Customer customer : customers) {
            names.put(customer.getId(), customer.getFirstName() + " " + customer.getLastName());
        }
        return names;
    }
}
