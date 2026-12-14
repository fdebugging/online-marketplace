/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * One order: items and total, the customer, the status timeline
 * (innovation feature), and buttons to move it forward, cancel it
 * (stock goes back), change the address or delete a finished order.
 */

import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money } from "../api/products";
import { canCancel, formatDate, isFinal, nextStatus, shortId } from "../api/orders";

export default function OrderDetails() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const [order, setOrder] = useState(null);
  const [customer, setCustomer] = useState(null);
  const [address, setAddress] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [message, setMessage] = useState(location.state?.successMessage || "");

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");

    axiosClient.get(`/orders/${id}`)
      .then((response) => {
        if (!active) return;
        setOrder(response.data);
        setAddress(response.data.shippingAddress || "");
        return axiosClient.get(`/customers/${response.data.customerId}`)
          .then((c) => active && setCustomer(c.data))
          .catch(() => active && setCustomer(null));
      })
      .catch((err) => active && setError(getApiError(err)))
      .finally(() => active && setLoading(false));

    return () => {
      active = false;
    };
  }, [id]);

  async function runAction(request, successText) {
    setActionError("");
    setMessage("");
    try {
      const response = await request();
      setOrder(response.data);
      setAddress(response.data.shippingAddress || "");
      setMessage(successText);
    } catch (err) {
      setActionError(getApiError(err));
    }
  }

  function moveTo(status) {
    runAction(
      () => axiosClient.patch(`/orders/${id}/status`, null, { params: { status } }),
      `Order marked as ${label(status).toLowerCase()}.`,
    );
  }

  function cancel() {
    if (!window.confirm("Cancel this order? Its stock will be put back.")) return;
    runAction(() => axiosClient.patch(`/orders/${id}/cancel`), "Order cancelled and stock put back.");
  }

  function saveAddress(event) {
    event.preventDefault();
    runAction(() => axiosClient.put(`/orders/${id}`, { shippingAddress: address }), "Shipping address updated.");
  }

  async function remove() {
    if (!window.confirm("Delete this order record? This can't be undone.")) return;
    try {
      await axiosClient.delete(`/orders/${id}`);
      navigate("/orders", { state: { successMessage: `Order ${shortId(id)} was deleted.` } });
    } catch (err) {
      setActionError(getApiError(err));
    }
  }

  if (loading) {
    return <div className="panel">Loading order...</div>;
  }

  if (error || !order) {
    return (
      <>
        <div className="alert alert-error" role="alert">{error || "Order not found."}</div>
        <Link className="btn btn-secondary" to="/orders">Back to orders</Link>
      </>
    );
  }

  const next = nextStatus(order.status);

  return (
    <>
      <div className="breadcrumb">
        <Link to="/orders">Orders</Link>{" / "}{shortId(order.id)}
      </div>

      <header className="page-header">
        <div>
          <h1>Order {shortId(order.id)}</h1>
          <p>
            {customer ? (
              <Link to={`/orders?customerId=${order.customerId}`}>
                {customer.firstName} {customer.lastName}
              </Link>
            ) : "Unknown customer"}
            {" · placed "}{formatDate(order.orderDate)}
          </p>
        </div>
        {isFinal(order.status) && (
          <div className="actions">
            <button type="button" className="btn btn-danger" onClick={remove}>Delete</button>
          </div>
        )}
      </header>

      {message && <div className="alert alert-success" role="status">{message}</div>}
      {actionError && <div className="alert alert-error" role="alert">{actionError}</div>}

      <div className="detail-grid">
        <section className="panel panel-flush">
          <div className="table-wrap">
            <table className="data">
              <thead>
                <tr>
                  <th>Product</th>
                  <th className="num">Price</th>
                  <th className="num">Qty</th>
                  <th className="num">Line total</th>
                </tr>
              </thead>
              <tbody>
                {order.items.map((item) => (
                  <tr key={item.productId}>
                    <td>
                      <Link className="cell-strong" to={`/products/${item.productId}`}>{item.productName}</Link>
                    </td>
                    <td className="num">{money(item.unitPrice)}</td>
                    <td className="num">{item.quantity}</td>
                    <td className="num">{money(item.lineTotal)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="order-total">
            <span>Total</span>
            <span className="price">{money(order.totalAmount)}</span>
          </div>
          <dl className="facts order-facts">
            <dt>Status</dt>
            <dd><span className={`badge badge-${order.status}`}>{label(order.status)}</span></dd>
            <dt>Ship to</dt>
            <dd>{order.shippingAddress}</dd>
            <dt>Order ID</dt>
            <dd>{order.id}</dd>
          </dl>
        </section>

        <aside className="panel">
          <h2>Status</h2>
          <div className="side-form">
            {next && (
              <button type="button" className="btn btn-primary" onClick={() => moveTo(next)}>
                Mark as {label(next).toLowerCase()}
              </button>
            )}
            {canCancel(order.status) && (
              <button type="button" className="btn btn-danger" onClick={cancel}>Cancel order</button>
            )}
            {order.status === "DELIVERED" && <p className="hint">This order is complete.</p>}
            {order.status === "CANCELLED" && (
              <p className="hint">This order was cancelled and its stock was put back.</p>
            )}
          </div>

          <h2>Timeline</h2>
          <ol className="timeline">
            {(order.statusHistory || []).map((change, index) => (
              <li key={index} className={change.status === "CANCELLED" ? "timeline-cancelled" : undefined}>
                <strong>{label(change.status)}</strong>
                <span>{formatDate(change.changedAt)}</span>
              </li>
            ))}
          </ol>

          {order.status === "PLACED" && (
            <form className="side-form" onSubmit={saveAddress}>
              <div className="field">
                <label htmlFor="address">Change shipping address</label>
                <input id="address" type="text" value={address}
                  onChange={(e) => setAddress(e.target.value)} required />
              </div>
              <button type="submit" className="btn btn-secondary">Save address</button>
            </form>
          )}
        </aside>
      </div>
    </>
  );
}
