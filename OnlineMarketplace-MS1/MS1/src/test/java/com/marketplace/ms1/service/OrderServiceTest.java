/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderServiceTest.java
 * Unit tests for OrderService. The repository, ProductService and
 * CustomerService are mocked with Mockito, and every Mono/Flux is checked
 * with StepVerifier. Covers the stock rules, totals, status changes,
 * cancelling and deleting.
 */
package com.marketplace.ms1.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.repository.OrderRepository;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductService productService;

    @Mock
    private CustomerService customerService;

    @InjectMocks
    private OrderService orderService;

    private Customer customer;
    private Product lamp;

    @BeforeEach
    void setUp() {
        customer = new Customer("Maya", "Chen", "maya@email.com", "416-555-0199",
                "12 Queen St", "Toronto", "Canada");
        customer.setId("c1");

        lamp = new Product("Desk Lamp", "Adjustable LED desk lamp", Category.HOME, 39.99, 3, null, "s1");
        lamp.setId("p1");
        lamp.setStatus(ProductStatus.AVAILABLE);
    }

    private Order request(OrderItem... items) {
        return new Order("c1", new ArrayList<>(List.of(items)), null);
    }

    private Order existingOrder(OrderStatus status) {
        Order order = new Order("c1", new ArrayList<>(List.of(new OrderItem("p1", 2))), "12 Queen St, Toronto");
        order.setId("o1");
        order.setOrderDate(LocalDateTime.now());
        order.moveTo(status);
        return order;
    }

    private void saveReturnsWhatItGets() {
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    }

    // ---------- Placing orders ----------

    @Test
    void placeOrder_reducesStockAndWorksOutTotal() {
        Product afterSale = new Product("Desk Lamp", "", Category.HOME, 39.99, 1, null, "s1");
        afterSale.setId("p1");
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(customer));
        when(productService.getProductById("p1")).thenReturn(Mono.just(lamp));
        when(productService.decreaseStock("p1", 2)).thenReturn(Mono.just(afterSale));
        saveReturnsWhatItGets();

        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 2))))
                .assertNext(order -> {
                    assertEquals(OrderStatus.PLACED, order.getStatus());
                    assertEquals(79.98, order.getTotalAmount());
                    assertEquals("Desk Lamp", order.getItems().get(0).getProductName());
                    assertEquals(39.99, order.getItems().get(0).getUnitPrice());
                    assertEquals(1, order.getStatusHistory().size());
                })
                .verifyComplete();

        verify(productService).decreaseStock("p1", 2);
    }

    @Test
    void placeOrder_usesCustomerAddressWhenNoneGiven() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(customer));
        when(productService.getProductById("p1")).thenReturn(Mono.just(lamp));
        when(productService.decreaseStock("p1", 1)).thenReturn(Mono.just(lamp));
        saveReturnsWhatItGets();

        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 1))))
                .assertNext(order -> assertEquals("12 Queen St, Toronto", order.getShippingAddress()))
                .verifyComplete();
    }

    @Test
    void placeOrder_notEnoughStock_isRejectedAndNothingChanges() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(customer));
        when(productService.getProductById("p1")).thenReturn(Mono.just(lamp));

        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 5))))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.CONFLICT)
                .verify();

        verify(productService, never()).decreaseStock(anyString(), anyInt());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void placeOrder_discontinuedProduct_isRejected() {
        lamp.setStatus(ProductStatus.DISCONTINUED);
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(customer));
        when(productService.getProductById("p1")).thenReturn(Mono.just(lamp));

        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 1))))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.CONFLICT)
                .verify();

        verify(productService, never()).decreaseStock(anyString(), anyInt());
    }

    @Test
    void placeOrder_unknownCustomer_returns404() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.error(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found with id: c1")));

        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 1))))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.NOT_FOUND)
                .verify();

        verifyNoInteractions(productService);
    }

    @Test
    void placeOrder_withNoItems_returns400() {
        StepVerifier.create(orderService.placeOrder(request()))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();

        verifyNoInteractions(customerService, productService, orderRepository);
    }

    @Test
    void placeOrder_withZeroQuantity_returns400() {
        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 0))))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();

        verifyNoInteractions(productService);
    }

    @Test
    void placeOrder_combinesTheSameProductIntoOneLine() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(customer));
        when(productService.getProductById("p1")).thenReturn(Mono.just(lamp));
        when(productService.decreaseStock("p1", 3)).thenReturn(Mono.just(lamp));
        saveReturnsWhatItGets();

        StepVerifier.create(orderService.placeOrder(request(new OrderItem("p1", 1), new OrderItem("p1", 2))))
                .assertNext(order -> {
                    assertEquals(1, order.getItems().size());
                    assertEquals(3, order.getItems().get(0).getQuantity());
                })
                .verifyComplete();
    }

    // ---------- Status changes ----------

    @Test
    void updateStatus_movesForwardAndAddsToTimeline() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.PLACED)));
        saveReturnsWhatItGets();

        StepVerifier.create(orderService.updateStatus("o1", OrderStatus.PROCESSING))
                .assertNext(order -> {
                    assertEquals(OrderStatus.PROCESSING, order.getStatus());
                    assertEquals(2, order.getStatusHistory().size());
                })
                .verifyComplete();
    }

    @Test
    void updateStatus_skippingAStep_returns400() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.PLACED)));

        StepVerifier.create(orderService.updateStatus("o1", OrderStatus.DELIVERED))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updateStatus_goingBackwards_returns400() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.SHIPPED)));

        StepVerifier.create(orderService.updateStatus("o1", OrderStatus.PLACED))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();
    }

    @Test
    void cancelOrder_putsStockBack() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.PLACED)));
        when(productService.increaseStock("p1", 2)).thenReturn(Mono.just(lamp));
        saveReturnsWhatItGets();

        StepVerifier.create(orderService.cancelOrder("o1"))
                .assertNext(order -> assertEquals(OrderStatus.CANCELLED, order.getStatus()))
                .verifyComplete();

        verify(productService).increaseStock("p1", 2);
    }

    @Test
    void cancelOrder_afterShipping_returns400AndKeepsStock() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.SHIPPED)));

        StepVerifier.create(orderService.cancelOrder("o1"))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();

        verify(productService, never()).increaseStock(anyString(), anyInt());
    }

    // ---------- Reading, editing and deleting ----------

    @Test
    void getOrderById_unknownId_returns404() {
        when(orderRepository.findById("missing")).thenReturn(Mono.empty());

        StepVerifier.create(orderService.getOrderById("missing"))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.NOT_FOUND)
                .verify();
    }

    @Test
    void updateShippingAddress_afterProcessingStarts_returns400() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.PROCESSING)));

        StepVerifier.create(orderService.updateShippingAddress("o1", "99 King St"))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();
    }

    @Test
    void deleteOrder_stillActive_returns409() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(existingOrder(OrderStatus.PLACED)));

        StepVerifier.create(orderService.deleteOrder("o1"))
                .expectErrorMatches(error -> error instanceof ResponseStatusException e
                        && e.getStatusCode() == HttpStatus.CONFLICT)
                .verify();

        verify(orderRepository, never()).delete(any(Order.class));
    }

    @Test
    void deleteOrder_delivered_isDeleted() {
        Order delivered = existingOrder(OrderStatus.DELIVERED);
        when(orderRepository.findById("o1")).thenReturn(Mono.just(delivered));
        when(orderRepository.delete(delivered)).thenReturn(Mono.empty());

        StepVerifier.create(orderService.deleteOrder("o1")).verifyComplete();

        verify(orderRepository).delete(delivered);
    }

    @Test
    void orderStatus_onlyAllowsForwardMovesAndCancelBeforeShipping() {
        assertTrue(OrderStatus.PLACED.canMoveTo(OrderStatus.PROCESSING));
        assertTrue(OrderStatus.PROCESSING.canMoveTo(OrderStatus.SHIPPED));
        assertTrue(OrderStatus.SHIPPED.canMoveTo(OrderStatus.DELIVERED));
        assertTrue(OrderStatus.PROCESSING.canMoveTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.SHIPPED.canMoveTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.DELIVERED.canMoveTo(OrderStatus.PLACED));
        assertFalse(OrderStatus.CANCELLED.canMoveTo(OrderStatus.PROCESSING));
    }
}
