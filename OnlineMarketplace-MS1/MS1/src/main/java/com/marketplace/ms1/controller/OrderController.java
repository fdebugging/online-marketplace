/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderController.java
 * REST API for orders in Microservice 1:
 *
 *   GET    /api/orders                         all orders, newest first (?status= to filter)
 *   GET    /api/orders/{id}                    one order
 *   GET    /api/orders/customer/{customerId}   a customer's order history
 *   POST   /api/orders                         place an order (201)
 *   PUT    /api/orders/{id}                    change the shipping address (PLACED only)
 *   PATCH  /api/orders/{id}/status?status=     move to the next status
 *   PATCH  /api/orders/{id}/cancel             cancel and put the stock back
 *   DELETE /api/orders/{id}                    delete a delivered or cancelled order (204)
 */
package com.marketplace.ms1.controller;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.service.OrderService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** Every order, newest first. With ?status=SHIPPED, only orders in that status. */
    @GetMapping
    public Flux<Order> getAllOrders(@RequestParam(required = false) OrderStatus status) {
        return status == null
                ? orderService.getAllOrders()
                : orderService.getOrdersByStatus(status);
    }

    /** A customer's order history (404 if the customer doesn't exist). */
    @GetMapping("/customer/{customerId}")
    public Flux<Order> getOrdersByCustomer(@PathVariable String customerId) {
        return orderService.getOrdersByCustomer(customerId);
    }

    /** One order, or 404. */
    @GetMapping("/{id}")
    public Mono<Order> getOrderById(@PathVariable String id) {
        return orderService.getOrderById(id);
    }

    /**
     * Places an order and returns 201 Created.
     * Missing fields return 400, an unknown customer or product 404,
     * and not enough stock 409 (nothing is changed in that case).
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Order> placeOrder(@Valid @RequestBody Order order) {
        return orderService.placeOrder(order);
    }

    /** Changes the shipping address. Body: { "shippingAddress": "..." }. */
    @PutMapping("/{id}")
    public Mono<Order> updateShippingAddress(@PathVariable String id,
                                             @RequestBody Map<String, String> body) {
        return orderService.updateShippingAddress(id, body.get("shippingAddress"));
    }

    /** Moves the order to a new status; invalid moves return 400. */
    @PatchMapping("/{id}/status")
    public Mono<Order> updateStatus(@PathVariable String id,
                                    @RequestParam OrderStatus status) {
        return orderService.updateStatus(id, status);
    }

    /** Cancels the order and puts the stock back; shipped orders return 400. */
    @PatchMapping("/{id}/cancel")
    public Mono<Order> cancelOrder(@PathVariable String id) {
        return orderService.cancelOrder(id);
    }

    /** Deletes a delivered or cancelled order and returns 204; others return 409. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteOrder(@PathVariable String id) {
        return orderService.deleteOrder(id);
    }
}
