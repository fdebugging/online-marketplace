/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * OrderStatus.java
 * The stages an order moves through. Orders only move forward:
 * PLACED -> PROCESSING -> SHIPPED -> DELIVERED.
 * PLACED or PROCESSING orders can also be CANCELLED.
 */
package com.marketplace.ms1.model;

public enum OrderStatus {
    PLACED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    /** Returns true if an order in this status may move to the given status. */
    public boolean canMoveTo(OrderStatus next) {
        if (next == null || next == this) {
            return false;
        }
        switch (this) {
            case PLACED:
                return next == PROCESSING || next == CANCELLED;
            case PROCESSING:
                return next == SHIPPED || next == CANCELLED;
            case SHIPPED:
                return next == DELIVERED;
            default:
                // DELIVERED and CANCELLED are final
                return false;
        }
    }

    /** Returns true once the order can't change any more. */
    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
