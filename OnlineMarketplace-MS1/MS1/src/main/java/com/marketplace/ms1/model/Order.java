/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * Order.java
 * A customer's order, stored in the "orders" collection.
 * The total, order date, status and status timeline are set by
 * OrderService, never taken from the request.
 */
package com.marketplace.ms1.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "orders")
public class Order {

    @Id
    private String id;

    @Indexed
    @NotBlank(message = "Customer is required")
    private String customerId;

    @NotEmpty(message = "An order needs at least one product")
    private List<@Valid OrderItem> items = new ArrayList<>();

    private Double totalAmount;

    private LocalDateTime orderDate;

    // Optional when placing an order: the customer's own address is used if it's empty
    private String shippingAddress;

    private OrderStatus status;

    // Innovation feature: every status the order has been in, with the time
    private List<StatusChange> statusHistory = new ArrayList<>();

    public Order() {
    }

    public Order(String customerId, List<OrderItem> items, String shippingAddress) {
        this.customerId = customerId;
        this.items = items;
        this.shippingAddress = shippingAddress;
    }

    /** Records a new status in both the status field and the timeline. */
    public void moveTo(OrderStatus newStatus) {
        this.status = newStatus;
        if (statusHistory == null) {
            statusHistory = new ArrayList<>();
        }
        statusHistory.add(new StatusChange(newStatus, LocalDateTime.now()));
    }

    /** Total number of units in the order. */
    public int getItemCount() {
        if (items == null) {
            return 0;
        }
        return items.stream()
                .mapToInt(item -> item.getQuantity() == null ? 0 : item.getQuantity())
                .sum();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    public Double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public List<StatusChange> getStatusHistory() { return statusHistory; }
    public void setStatusHistory(List<StatusChange> statusHistory) { this.statusHistory = statusHistory; }
}
