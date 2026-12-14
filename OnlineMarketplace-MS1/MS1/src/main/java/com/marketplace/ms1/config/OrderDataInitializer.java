/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderDataInitializer.java
 * Adds two sample orders on startup if the orders collection is empty and
 * at least one customer and two products exist: one DELIVERED order (with a
 * full status timeline) and one PLACED order. They are saved directly as
 * history, so product stock isn't changed.
 */
package com.marketplace.ms1.config;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.StatusChange;
import com.marketplace.ms1.repository.CustomerRepository;
import com.marketplace.ms1.repository.OrderRepository;
import com.marketplace.ms1.repository.ProductRepository;

import reactor.core.publisher.Mono;

@Configuration
public class OrderDataInitializer {

    @Bean
    public CommandLineRunner initializeOrders(OrderRepository orderRepository,
                                              CustomerRepository customerRepository,
                                              ProductRepository productRepository) {
        return args -> orderRepository.count()
                .filter(count -> count == 0)
                .flatMap(empty -> Mono.zip(
                        customerRepository.findAll().collectList(),
                        productRepository.findAll().collectList()))
                .filter(data -> !data.getT1().isEmpty() && data.getT2().size() >= 2)
                .flatMapMany(data -> orderRepository.saveAll(
                        buildSampleOrders(data.getT1().get(0), data.getT2())))
                .then()
                .onErrorResume(error -> {
                    System.err.println("Sample orders were not added: " + error.getMessage());
                    return Mono.empty();
                })
                .block();
    }

    /** One delivered order from last week and one order placed today. */
    private List<Order> buildSampleOrders(Customer customer, List<Product> products) {
        String address = customer.getShippingAddress() + ", " + customer.getCity();
        LocalDateTime lastWeek = LocalDateTime.now().minusDays(7);

        Order delivered = sampleOrder(customer, address, lastWeek,
                item(products.get(0), 1), item(products.get(1), 2));
        delivered.setStatus(OrderStatus.DELIVERED);
        delivered.setStatusHistory(new ArrayList<>(List.of(
                new StatusChange(OrderStatus.PLACED, lastWeek),
                new StatusChange(OrderStatus.PROCESSING, lastWeek.plusHours(3)),
                new StatusChange(OrderStatus.SHIPPED, lastWeek.plusDays(1)),
                new StatusChange(OrderStatus.DELIVERED, lastWeek.plusDays(3)))));

        LocalDateTime today = LocalDateTime.now().minusHours(1);
        Order placed = sampleOrder(customer, address, today, item(products.get(0), 1));
        placed.setStatus(OrderStatus.PLACED);
        placed.setStatusHistory(new ArrayList<>(List.of(new StatusChange(OrderStatus.PLACED, today))));

        return List.of(delivered, placed);
    }

    private Order sampleOrder(Customer customer, String address, LocalDateTime date, OrderItem... items) {
        Order order = new Order(customer.getId(), new ArrayList<>(List.of(items)), address);
        order.setOrderDate(date);
        double total = 0;
        for (OrderItem item : items) {
            total += item.getLineTotal();
        }
        order.setTotalAmount(Math.round(total * 100.0) / 100.0);
        return order;
    }

    private OrderItem item(Product product, int quantity) {
        OrderItem item = new OrderItem(product.getId(), quantity);
        item.setProductName(product.getName());
        item.setUnitPrice(product.getPrice());
        return item;
    }
}
