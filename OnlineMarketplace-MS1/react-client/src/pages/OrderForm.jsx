/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242) - Role 4 (Orders), taken over from Ildaphonse Cornolius
 * Submission date: December 14, 2026
 *
 * Place an order: choose a customer and a quantity for each product.
 * The total updates as quantities change; MS1 checks the stock and works
 * out the real total. Not enough stock comes back as a 409 message.
 */

import { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money } from "../api/products";

export default function OrderForm() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [customers, setCustomers] = useState([]);
  const [products, setProducts] = useState([]);
  const [customerId, setCustomerId] = useState(searchParams.get("customerId") || "");
  const [shippingAddress, setShippingAddress] = useState("");
  const [quantities, setQuantities] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    Promise.all([axiosClient.get("/customers"), axiosClient.get("/products")])
      .then(([customerResponse, productResponse]) => {
        setCustomers(customerResponse.data);
        setProducts(productResponse.data.filter((p) => p.status !== "DISCONTINUED"));
      })
      .catch((err) => setError(getApiError(err)))
      .finally(() => setLoading(false));
  }, []);

  const total = useMemo(
    () => products.reduce((sum, p) => sum + (p.price ?? 0) * (Number(quantities[p.id]) || 0), 0),
    [products, quantities],
  );

  function setQuantity(productId, value) {
    setQuantities((previous) => ({ ...previous, [productId]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");

    const items = Object.entries(quantities)
      .map(([productId, quantity]) => ({ productId, quantity: Number(quantity) || 0 }))
      .filter((item) => item.quantity > 0);

    if (!customerId) {
      setError("Please choose a customer.");
      return;
    }
    if (items.length === 0) {
      setError("Please enter a quantity for at least one product.");
      return;
    }

    setSaving(true);
    try {
      const response = await axiosClient.post("/orders", {
        customerId,
        items,
        shippingAddress: shippingAddress.trim() || null,
      });
      navigate(`/orders/${response.data.id}`, {
        state: { successMessage: "Order placed successfully." },
      });
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <div className="breadcrumb">
        <Link to="/orders">Orders</Link>{" / "}Place an order
      </div>

      <header className="page-header">
        <div>
          <h1>Place an order</h1>
          <p>Stock is checked for every product. If anything is short, nothing is ordered.</p>
        </div>
      </header>

      {error && <div className="alert alert-error" role="alert">{error}</div>}

      {loading ? (
        <div className="panel">Loading...</div>
      ) : (
        <form onSubmit={handleSubmit} noValidate>
          <section className="panel">
            <div className="form-grid">
              <div className="field">
                <label htmlFor="customerId">Customer</label>
                <select id="customerId" value={customerId} onChange={(e) => setCustomerId(e.target.value)}>
                  <option value="">Choose a customer</option>
                  {customers.map((c) => (
                    <option key={c.id} value={c.id}>{c.firstName} {c.lastName} ({c.email})</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label htmlFor="shippingAddress">
                  Shipping address <span className="hint">(optional)</span>
                </label>
                <input id="shippingAddress" type="text" value={shippingAddress}
                  onChange={(e) => setShippingAddress(e.target.value)}
                  placeholder="Leave empty to use the customer's address" />
              </div>
            </div>
          </section>

          <section className="panel panel-flush">
            {products.length === 0 ? (
              <div className="empty">
                <h3>No products to order</h3>
                <p>Add products first, then come back to place an order.</p>
              </div>
            ) : (
              <div className="table-wrap">
                <table className="data">
                  <thead>
                    <tr>
                      <th>Product</th>
                      <th className="num">Price</th>
                      <th className="num">In stock</th>
                      <th className="num">Quantity</th>
                    </tr>
                  </thead>
                  <tbody>
                    {products.map((p) => (
                      <tr key={p.id}>
                        <td>
                          <span className="cell-strong">{p.name}</span>
                          <span className="cell-sub">{label(p.category)}</span>
                        </td>
                        <td className="num">{money(p.price)}</td>
                        <td className="num">{p.quantity}</td>
                        <td className="num">
                          <input className="qty-input" type="number" min="0" step="1"
                            aria-label={`Quantity of ${p.name}`}
                            value={quantities[p.id] ?? ""}
                            placeholder="0"
                            onChange={(e) => setQuantity(p.id, e.target.value)} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          <div className="form-actions order-summary">
            <div>Total: <strong>{money(total)}</strong></div>
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {saving ? "Placing order..." : "Place order"}
            </button>
            <Link className="btn btn-secondary" to="/orders">Cancel</Link>
          </div>
        </form>
      )}
    </>
  );
}
