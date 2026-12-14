/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms1.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockUser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.service.CustomerService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@WebFluxTest(controllers = CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CustomerService customerService;

    private Customer customer;

    // Configures authentication and sample test data.
    @BeforeEach
    void setUp() {

        webTestClient = webTestClient
                .mutateWith(mockUser().roles("ADMIN"))
                .mutateWith(csrf());

        customer = new Customer(
                "Alex",
                "Morgan",
                "alex@example.com",
                "416-555-0101",
                "123 Sample Street",
                "Toronto",
                "Canada"
        );

        customer.setId("customer-001");
    }

    // Test 1: Retrieve all customers.
    @Test
    void getAllCustomersReturns200() {

        when(customerService.getAllCustomers())
                .thenReturn(Flux.just(customer));

        webTestClient.get()
                .uri("/api/customers")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Customer.class)
                .hasSize(1);
    }

    // Test 2: Retrieve an individual customer.
    @Test
    void getCustomerByIdReturns200() {

        when(customerService.getCustomerById("customer-001"))
                .thenReturn(Mono.just(customer));

        webTestClient.get()
                .uri("/api/customers/customer-001")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.firstName").isEqualTo("Alex")
                .jsonPath("$.email").isEqualTo("alex@example.com");
    }

    // Test 3: Return 404 for a missing customer.
    @Test
    void getMissingCustomerReturns404() {

        when(customerService.getCustomerById("missing-id"))
                .thenReturn(Mono.error(
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found with id: missing-id"
                    )
                ));

        webTestClient.get()
                .uri("/api/customers/missing-id")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error")
                .isEqualTo(
                    "Customer not found with id: missing-id");
    }

    // Test 4: Register a valid customer.
    @Test
    void createCustomerReturns201() {

        when(customerService.createCustomer(any(Customer.class)))
                .thenReturn(Mono.just(customer));

        webTestClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo("customer-001");
    }

    // Test 5: Reject an invalid email.
    @Test
    void invalidEmailReturns400() {

        customer.setEmail("invalid-email");

        webTestClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.email")
                .isEqualTo("Enter a valid email address");

        verify(customerService, never())
                .createCustomer(any(Customer.class));
    }

    // Test 6: Reject a missing first name.
    @Test
    void missingFirstNameReturns400() {

        customer.setFirstName("");

        webTestClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.firstName")
                .isEqualTo("First name is required");

        verify(customerService, never())
                .createCustomer(any(Customer.class));
    }

    // Test 7: Reject an invalid phone number.
    @Test
    void invalidPhoneReturns400() {

        customer.setPhone("invalid-phone");

        webTestClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.phone")
                .isEqualTo("Enter a 10-digit phone number, e.g. 416-555-0123");    }

    // Test 8: Reject a duplicate email.
    @Test
    void duplicateEmailReturns409() {

        when(customerService.createCustomer(any(Customer.class)))
                .thenReturn(Mono.error(
                    new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A customer with this email already exists."
                    )
                ));

        webTestClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.error")
                .isEqualTo(
                    "A customer with this email already exists.");
    }

    // Test 9: Update an existing customer.
    @Test
    void updateCustomerReturns200() {

        customer.setCity("Markham");

        when(customerService.updateCustomer(
                eq("customer-001"), any(Customer.class)))
                .thenReturn(Mono.just(customer));

        webTestClient.put()
                .uri("/api/customers/customer-001")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.city").isEqualTo("Markham");
    }

    // Test 10: Delete an existing customer.
    @Test
    void deleteCustomerReturns204() {

        when(customerService.deleteCustomer("customer-001"))
                .thenReturn(Mono.empty());

        webTestClient.delete()
                .uri("/api/customers/customer-001")
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();

        verify(customerService)
                .deleteCustomer("customer-001");
    }

    // Test 11: Delete a missing customer.
    @Test
    void deleteMissingCustomerReturns404() {

        when(customerService.deleteCustomer("missing-id"))
                .thenReturn(Mono.error(
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found with id: missing-id"
                    )
                ));

        webTestClient.delete()
                .uri("/api/customers/missing-id")
                .exchange()
                .expectStatus().isNotFound();
    }

    // Test 12: Register a customer without an optional country.
    @Test
    void optionalCountryReturns201() {

        customer.setCountry(null);

        when(customerService.createCustomer(any(Customer.class)))
                .thenReturn(Mono.just(customer));

        webTestClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isCreated();
    }

    // Test 13: Reject an update containing an invalid email.
    @Test
    void updateInvalidEmailReturns400() {

        customer.setEmail("bad-email");

        webTestClient.put()
                .uri("/api/customers/customer-001")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(customer)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.email").exists();

        verify(customerService, never())
                .updateCustomer(anyString(), any(Customer.class));
    }
}