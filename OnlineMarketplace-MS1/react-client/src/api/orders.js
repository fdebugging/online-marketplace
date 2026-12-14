/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * Shared helpers for the order pages. All calls go through MS2.
 */

export const ORDER_STATUSES = [
  "PLACED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED",
];

// The forward moves MS1 allows (cancelling is handled separately).
const NEXT_STATUS = {
  PLACED: "PROCESSING",
  PROCESSING: "SHIPPED",
  SHIPPED: "DELIVERED",
};

export function nextStatus(status) {
  return NEXT_STATUS[status] || null;
}

export function canCancel(status) {
  return status === "PLACED" || status === "PROCESSING";
}

export function isFinal(status) {
  return status === "DELIVERED" || status === "CANCELLED";
}

// "6b1a02f2507fac5173b533ec" -> "#B533EC"
export function shortId(id) {
  return id ? "#" + id.slice(-6).toUpperCase() : "";
}

export function formatDate(value) {
  if (!value) return "";
  return new Date(value).toLocaleString("en-CA", {
    month: "short", day: "numeric", year: "numeric",
    hour: "numeric", minute: "2-digit",
  });
}

export function customerName(customers, customerId) {
  const customer = customers.find((c) => c.id === customerId);
  return customer ? `${customer.firstName} ${customer.lastName}` : "Unknown customer";
}
