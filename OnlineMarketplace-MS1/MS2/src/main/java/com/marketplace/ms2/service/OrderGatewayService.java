/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderGatewayService.java
 * Calls MS1's order REST API through Eureka (MS1's address is http://ms1,
 * resolved by the @LoadBalanced WebClient). Forwards the caller's HTTP Basic
 * login and returns MS1's status code and JSON body unchanged, so React sees
 * the same 400 / 404 / 409 errors as MS1.
 */

package com.marketplace.ms2.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Service
public class OrderGatewayService {

    private static final String ORDERS = "/api/orders";

    private final WebClient ms1WebClient;

    public OrderGatewayService(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    // All orders, optionally only one status.
    public Mono<ResponseEntity<byte[]>> getAllOrders(String status, String authorization) {
        return forward(ms1WebClient.get().uri(builder -> {
            builder.path(ORDERS);
            if (status != null && !status.isBlank()) {
                builder.queryParam("status", status);
            }
            return builder.build();
        }), authorization);
    }

    // One order by ID.
    public Mono<ResponseEntity<byte[]>> getOrderById(String id, String authorization) {
        return forward(ms1WebClient.get().uri(ORDERS + "/{id}", id), authorization);
    }

    // A customer's order history.
    public Mono<ResponseEntity<byte[]>> getOrdersByCustomer(String customerId, String authorization) {
        return forward(ms1WebClient.get().uri(ORDERS + "/customer/{customerId}", customerId), authorization);
    }

    // Places an order.
    public Mono<ResponseEntity<byte[]>> placeOrder(String body, String authorization) {
        return forward(ms1WebClient.post()
                .uri(ORDERS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body), authorization);
    }

    // Changes the shipping address.
    public Mono<ResponseEntity<byte[]>> updateOrder(String id, String body, String authorization) {
        return forward(ms1WebClient.put()
                .uri(ORDERS + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body), authorization);
    }

    // Moves the order to a new status.
    public Mono<ResponseEntity<byte[]>> updateStatus(String id, String status, String authorization) {
        return forward(ms1WebClient.patch()
                .uri(builder -> builder.path(ORDERS + "/{id}/status")
                        .queryParam("status", status)
                        .build(id)), authorization);
    }

    // Cancels the order (MS1 puts the stock back).
    public Mono<ResponseEntity<byte[]>> cancelOrder(String id, String authorization) {
        return forward(ms1WebClient.patch().uri(ORDERS + "/{id}/cancel", id), authorization);
    }

    // Deletes a delivered or cancelled order.
    public Mono<ResponseEntity<byte[]>> deleteOrder(String id, String authorization) {
        return forward(ms1WebClient.delete().uri(ORDERS + "/{id}", id), authorization);
    }

    // Sends the login on to MS1 and returns MS1's response as it is.
    // Same approach as the product and customer gateways.
    private Mono<ResponseEntity<byte[]>> forward(WebClient.RequestHeadersSpec<?> request,
                                                 String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return Mono.just(ResponseEntity.status(401).<byte[]>build());
        }

        return request
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .exchangeToMono(response -> {
                    // MS1 redirects to its login page when the login is wrong.
                    if (response.statusCode().is3xxRedirection()) {
                        return response.releaseBody()
                                .thenReturn(ResponseEntity.status(401).<byte[]>build());
                    }

                    return response.toEntity(byte[].class)
                            .map(entity -> {
                                var result = ResponseEntity.status(entity.getStatusCode());
                                if (entity.getHeaders().getContentType() != null) {
                                    result.contentType(entity.getHeaders().getContentType());
                                }
                                return result.body(entity.getBody());
                            });
                });
    }
}
