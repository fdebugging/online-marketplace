/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * StatusChange.java
 * One entry in an order's status timeline (innovation feature):
 * the status the order moved to and when.
 */
package com.marketplace.ms1.model;

import java.time.LocalDateTime;

public class StatusChange {

    private OrderStatus status;
    private LocalDateTime changedAt;

    public StatusChange() {
    }

    public StatusChange(OrderStatus status, LocalDateTime changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
