/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * Order history: every order, newest first, filterable by customer
 * (GET /api/orders/customer/{id}) and by status.
 */

import { useEffect, useState } from "react";
import { Link, useLocation, useSearchParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money } from "../api/products";
import { ORDER_STATUSES, customerName, formatDate, shortId } from "../api/orders";

export default function OrderList() {
  const location = useLocation();
  const [searchParams, setSearchParams] = useSearchParams();
  const customerId = searchParams.get("customerId") || "";
  const status = searchParams.get("status") || "";

  const [orders, setOrders] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const message = location.state?.successMessage || "";

  useEffect(() => {
    axiosClient.get("/customers")
      .then((response) => setCustomers(response.data))
      .catch(() => setCustomers([]));
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");

    const request = customerId
      ? axiosClient.get(`/orders/customer/${encodeURIComponent(customerId)}`)
      : axiosClient.get("/orders", { params: { status: status || undefined } });

    request
      .then((response) => {
        if (!active) return;
        const list = status
          ? response.data.filter((order) => order.status === status)
          : response.data;
        setOrders(list);
      })
      .catch((err) => {
        if (active) setError(getApiError(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [customerId, status]);

  function updateFilter(name, value) {
    const next = { customerId, status, [name]: value };
    Object.keys(next).forEach((key) => !next[key] && delete next[key]);
    setSearchParams(next);
  }

  return (
    <>
      <header className="page-header">
        <div>
          <h1>Order history</h1>
          <p>Every order placed on the marketplace, newest first.</p>
        </div>
        <Link className="btn btn-primary" to="/orders/new">Place an order</Link>
      </header>

      {message && <div className="alert alert-success" role="status">{message}</div>}
      {error && <div className="alert alert-error" role="alert">{error}</div>}

      <div className="toolbar">
        <form onSubmit={(e) => e.preventDefault()}>
          <div className="field">
            <label htmlFor="customer">Customer</label>
            <select id="customer" value={customerId}
              onChange={(e) => updateFilter("customerId", e.target.value)}>
              <option value="">All customers</option>
              {customers.map((c) => (
                <option key={c.id} value={c.id}>{c.firstName} {c.lastName}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="status">Status</label>
            <select id="status" value={status}
              onChange={(e) => updateFilter("status", e.target.value)}>
              <option value="">All statuses</option>
              {ORDER_STATUSES.map((s) => (
                <option key={s} value={s}>{label(s)}</option>
              ))}
            </select>
          </div>
          {(customerId || status) && (
            <button type="button" className="btn btn-secondary" onClick={() => setSearchParams({})}>
              Clear
            </button>
          )}
        </form>
      </div>

      {loading ? (
        <div className="panel">Loading orders...</div>
      ) : (
        <section className="panel panel-flush">
          {orders.length === 0 ? (
            <div className="empty">
              <h3>No orders found</h3>
              <p>Orders appear here once a customer places one.</p>
              <Link className="btn btn-primary" to="/orders/new">Place an order</Link>
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Order</th>
                    <th>Customer</th>
                    <th>Placed</th>
                    <th className="num">Items</th>
                    <th className="num">Total</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {orders.map((order) => (
                    <tr key={order.id}>
                      <td>
                        <Link className="cell-strong" to={`/orders/${order.id}`}>{shortId(order.id)}</Link>
                      </td>
                      <td>{customerName(customers, order.customerId)}</td>
                      <td>{formatDate(order.orderDate)}</td>
                      <td className="num">{order.itemCount}</td>
                      <td className="num">{money(order.totalAmount)}</td>
                      <td><span className={`badge badge-${order.status}`}>{label(order.status)}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </>
  );
}
