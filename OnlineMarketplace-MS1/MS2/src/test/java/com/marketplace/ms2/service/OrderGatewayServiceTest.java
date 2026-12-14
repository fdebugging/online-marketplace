/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderGatewayServiceTest.java
 * Unit tests for the MS2 order gateway. Instead of a running MS1, the
 * WebClient gets a fake exchange function that records each request and
 * returns a prepared response, so we can check what MS2 sends to MS1 and
 * what it hands back to React.
 */

package com.marketplace.ms2.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class OrderGatewayServiceTest {

    private static final String AUTH = "Basic YWRtaW5AbWFya2V0LmNvbTphZG1pbjEyMw==";

    private final AtomicReference<ClientRequest> lastRequest = new AtomicReference<>();
    private ClientResponse nextResponse;
    private OrderGatewayService service;

    @BeforeEach
    void setUp() {
        lastRequest.set(null);
        nextResponse = json(HttpStatus.OK, "[]");

        WebClient webClient = WebClient.builder()
                .baseUrl("http://ms1")
                .exchangeFunction(request -> {
                    lastRequest.set(request);
                    return Mono.just(nextResponse);
                })
                .build();

        service = new OrderGatewayService(webClient);
    }

    private static ClientResponse json(HttpStatus status, String body) {
        return ClientResponse.create(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build();
    }

    private static String text(byte[] body) {
        return new String(body, StandardCharsets.UTF_8);
    }

    @Test
    void getAllOrders_forwardsLoginAndReturnsMs1Body() {
        nextResponse = json(HttpStatus.OK, "[{\"status\":\"PLACED\"}]");

        StepVerifier.create(service.getAllOrders(null, AUTH))
                .assertNext(response -> {
                    assertEquals(200, response.getStatusCode().value());
                    assertEquals("[{\"status\":\"PLACED\"}]", text(response.getBody()));
                })
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.GET, sent.method());
        assertEquals("/api/orders", sent.url().getPath());
        assertNull(sent.url().getQuery());
        assertEquals(AUTH, sent.headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void getAllOrders_passesStatusFilter() {
        StepVerifier.create(service.getAllOrders("SHIPPED", AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertEquals("status=SHIPPED", lastRequest.get().url().getQuery());
    }

    @Test
    void missingLogin_returns401WithoutCallingMs1() {
        StepVerifier.create(service.getAllOrders(null, null))
                .assertNext(response -> assertEquals(401, response.getStatusCode().value()))
                .verifyComplete();

        assertNull(lastRequest.get());
    }

    @Test
    void getOrdersByCustomer_callsCustomerPath() {
        StepVerifier.create(service.getOrdersByCustomer("c1", AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertEquals("/api/orders/customer/c1", lastRequest.get().url().getPath());
    }

    @Test
    void placeOrder_postsJsonAndReturns201() {
        nextResponse = json(HttpStatus.CREATED, "{\"id\":\"o1\"}");

        StepVerifier.create(service.placeOrder("{\"customerId\":\"c1\"}", AUTH))
                .assertNext(response -> assertEquals(201, response.getStatusCode().value()))
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.POST, sent.method());
        assertEquals("/api/orders", sent.url().getPath());
        assertEquals(MediaType.APPLICATION_JSON, sent.headers().getContentType());
    }

    @Test
    void placeOrder_notEnoughStock_409PassedThrough() {
        nextResponse = json(HttpStatus.CONFLICT, "{\"error\":\"Not enough stock for 'Desk Lamp'\"}");

        StepVerifier.create(service.placeOrder("{}", AUTH))
                .assertNext(response -> {
                    assertEquals(409, response.getStatusCode().value());
                    assertEquals("{\"error\":\"Not enough stock for 'Desk Lamp'\"}", text(response.getBody()));
                })
                .verifyComplete();
    }

    @Test
    void updateStatus_patchesWithStatusParam() {
        StepVerifier.create(service.updateStatus("o1", "SHIPPED", AUTH))
                .expectNextCount(1)
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.PATCH, sent.method());
        assertEquals("/api/orders/o1/status", sent.url().getPath());
        assertEquals("status=SHIPPED", sent.url().getQuery());
    }

    @Test
    void cancelOrder_patchesCancelPath() {
        StepVerifier.create(service.cancelOrder("o1", AUTH))
                .expectNextCount(1)
                .verifyComplete();

        assertEquals(HttpMethod.PATCH, lastRequest.get().method());
        assertEquals("/api/orders/o1/cancel", lastRequest.get().url().getPath());
    }

    @Test
    void deleteOrder_returns204() {
        nextResponse = ClientResponse.create(HttpStatus.NO_CONTENT).build();

        StepVerifier.create(service.deleteOrder("o1", AUTH))
                .assertNext(response -> assertEquals(204, response.getStatusCode().value()))
                .verifyComplete();

        assertEquals(HttpMethod.DELETE, lastRequest.get().method());
    }
}
