/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderControllerTest.java
 * Tests the order REST endpoints with WebTestClient and a mocked
 * OrderService: status codes, validation errors and error responses.
 */
package com.marketplace.ms1.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockUser;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.exception.InsufficientStockException;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.service.OrderService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@WebFluxTest(controllers = OrderController.class)
class OrderControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private OrderService orderService;

    private Order order;

    /** Logs in as ADMIN, adds a CSRF token, and creates a sample order. */
    @BeforeEach
    void setUp() {
        webTestClient = webTestClient
                .mutateWith(mockUser().roles("ADMIN"))
                .mutateWith(csrf());

        OrderItem item = new OrderItem("p1", 2);
        item.setProductName("Desk Lamp");
        item.setUnitPrice(39.99);
        order = new Order("c1", new ArrayList<>(List.of(item)), "12 Queen St, Toronto");
        order.setId("o1");
        order.setTotalAmount(79.98);
        order.setOrderDate(LocalDateTime.now());
        order.moveTo(OrderStatus.PLACED);
    }

    @Test
    void getAll_returns200AndList() {
        when(orderService.getAllOrders()).thenReturn(Flux.just(order));

        webTestClient.get().uri("/api/orders")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Order.class).hasSize(1);
    }

    @Test
    void getById_returnsTheOrderWithItsTotal() {
        when(orderService.getOrderById("o1")).thenReturn(Mono.just(order));

        webTestClient.get().uri("/api/orders/o1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalAmount").isEqualTo(79.98)
                .jsonPath("$.status").isEqualTo("PLACED")
                .jsonPath("$.items[0].productName").isEqualTo("Desk Lamp");
    }

    @Test
    void getById_unknown_returns404WithMessage() {
        when(orderService.getOrderById("missing")).thenReturn(Mono.error(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: missing")));

        webTestClient.get().uri("/api/orders/missing")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Order not found with id: missing");
    }

    @Test
    void placeOrder_valid_returns201() {
        when(orderService.placeOrder(any(Order.class))).thenReturn(Mono.just(order));

        webTestClient.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"customerId\":\"c1\",\"items\":[{\"productId\":\"p1\",\"quantity\":2}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo("o1");
    }

    @Test
    void placeOrder_missingCustomerAndItems_returns400WithFieldErrors() {
        webTestClient.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"items\":[]}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.customerId").isEqualTo("Customer is required")
                .jsonPath("$.items").isEqualTo("An order needs at least one product");

        verify(orderService, never()).placeOrder(any(Order.class));
    }

    @Test
    void placeOrder_notEnoughStock_returns409() {
        when(orderService.placeOrder(any(Order.class))).thenReturn(Mono.error(
                new InsufficientStockException("Desk Lamp", 5, 3)));

        webTestClient.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"customerId\":\"c1\",\"items\":[{\"productId\":\"p1\",\"quantity\":5}]}")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.error").exists();
    }

    @Test
    void updateStatus_valid_returns200() {
        Order processing = order;
        processing.moveTo(OrderStatus.PROCESSING);
        when(orderService.updateStatus("o1", OrderStatus.PROCESSING)).thenReturn(Mono.just(processing));

        webTestClient.patch().uri("/api/orders/o1/status?status=PROCESSING")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("PROCESSING")
                .jsonPath("$.statusHistory.length()").isEqualTo(2);
    }

    @Test
    void updateStatus_invalidMove_returns400() {
        when(orderService.updateStatus("o1", OrderStatus.DELIVERED)).thenReturn(Mono.error(
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "An order can't move from PLACED to DELIVERED")));

        webTestClient.patch().uri("/api/orders/o1/status?status=DELIVERED")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void cancel_returns200() {
        order.moveTo(OrderStatus.CANCELLED);
        when(orderService.cancelOrder("o1")).thenReturn(Mono.just(order));

        webTestClient.patch().uri("/api/orders/o1/cancel")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("CANCELLED");
    }

    @Test
    void delete_returns204() {
        when(orderService.deleteOrder("o1")).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/orders/o1")
                .exchange()
                .expectStatus().isNoContent();
    }
}
