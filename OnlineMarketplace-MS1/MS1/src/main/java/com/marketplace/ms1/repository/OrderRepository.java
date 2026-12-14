/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderRepository.java
 * Reactive MongoDB access for orders.
 */
package com.marketplace.ms1.repository;

import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderStatus;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import reactor.core.publisher.Flux;

public interface OrderRepository extends ReactiveMongoRepository<Order, String> {

    /** A customer's order history, newest first. */
    Flux<Order> findByCustomerIdOrderByOrderDateDesc(String customerId);

    /** All orders in one status, e.g. every order waiting to ship. */
    Flux<Order> findByStatus(OrderStatus status);

    /** Every order, newest first. */
    Flux<Order> findAllByOrderByOrderDateDesc();
}
