/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderGatewayController.java
 * Order endpoints in MS2 (the gateway). React calls these, and each one
 * is forwarded to MS1 through Eureka by OrderGatewayService.
 *
 *   GET    /api/orders                         all orders (?status= to filter)
 *   GET    /api/orders/{id}                    one order
 *   GET    /api/orders/customer/{customerId}   a customer's order history
 *   POST   /api/orders                         place an order
 *   PUT    /api/orders/{id}                    change the shipping address
 *   PATCH  /api/orders/{id}/status?status=     move to the next status
 *   PATCH  /api/orders/{id}/cancel             cancel the order
 *   DELETE /api/orders/{id}                    delete a finished order
 */

package com.marketplace.ms2.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms2.service.OrderGatewayService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
public class OrderGatewayController {

    private final OrderGatewayService orderService;

    public OrderGatewayController(OrderGatewayService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Mono<ResponseEntity<byte[]>> getAllOrders(
            @RequestParam(required = false) String status,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.getAllOrders(status, authorization);
    }

    // Declared before /{id} so "customer" is not read as an ID.
    @GetMapping("/customer/{customerId}")
    public Mono<ResponseEntity<byte[]>> getOrdersByCustomer(
            @PathVariable String customerId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.getOrdersByCustomer(customerId, authorization);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> getOrderById(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.getOrderById(id, authorization);
    }

    @PostMapping
    public Mono<ResponseEntity<byte[]>> placeOrder(
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.placeOrder(body, authorization);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> updateOrder(
            @PathVariable String id,
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.updateOrder(id, body, authorization);
    }

    @PatchMapping("/{id}/status")
    public Mono<ResponseEntity<byte[]>> updateStatus(
            @PathVariable String id,
            @RequestParam String status,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.updateStatus(id, status, authorization);
    }

    @PatchMapping("/{id}/cancel")
    public Mono<ResponseEntity<byte[]>> cancelOrder(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.cancelOrder(id, authorization);
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> deleteOrder(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.deleteOrder(id, authorization);
    }
}
