/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */
import SellerList from "./pages/SellerList";
import { useState } from "react";
import Login from "./pages/Login";
import { clearApiCredentials } from "./api/axiosClient";
import {
  BrowserRouter,
  Routes,
  Route,
  NavLink,
  Link,
} from "react-router-dom";
import CustomerList from "./pages/CustomerList";
import CustomerForm from "./pages/CustomerForm";
import CustomerDetails from "./pages/CustomerDetails";
import ApiActivity from "./pages/ApiActivity";
import ProductList from "./pages/ProductList";
import ProductForm from "./pages/ProductForm";
import ProductDetails from "./pages/ProductDetails";
import ProductsBySeller from "./pages/ProductsBySeller";
import OrderList from "./pages/OrderList";
import OrderForm from "./pages/OrderForm";
import OrderDetails from "./pages/OrderDetails";

// Shared navigation for all marketplace modules.
function Sidebar({ email, onLogout }) {
  return (
    <aside className="sidebar">
      <Link className="brand" to="/">
        <span className="brand-mark"></span>
        <span>
          Group 3 Market
          <small>Marketplace management</small>
        </span>
      </Link>

      <nav className="nav">
        <NavLink to="/" end>Home</NavLink>

        <div className="nav-section">Catalogue</div>

        <NavLink to="/sellers">Manage sellers</NavLink>
        <NavLink to="/products">Manage products</NavLink>
        <NavLink to="/products-by-seller">
          Products by seller
        </NavLink>

        <div className="nav-section">
          Customers and orders
        </div>

        <NavLink to="/customers">Customer profiles</NavLink>
        <NavLink to="/orders/new">Place an order</NavLink>
        <NavLink to="/orders" end>Order history</NavLink>
        <div className="nav-section">System monitoring</div>
        <NavLink to="/activity">API Activity</NavLink>

      </nav>

    <div className="sidebar-footer">
      <p style={{ fontSize: "12px", overflowWrap: "anywhere" }}>
        {email}
      </p>

      <button
        className="btn btn-sidebar"
        onClick={onLogout}
      >
        Log out
      </button>
    </div>
    </aside>
  );
}

// Main marketplace dashboard.
function Dashboard() {
  const areas = [
    {
      title: "Seller Management",
      description: "Manage registered sellers.",
      path: "/sellers",
    },
    {
      title: "Product Management",
      description: "Manage products and inventory.",
      path: "/products",
    },
    {
      title: "Customer Profiles",
      description: "Register and manage customers.",
      path: "/customers",
    },
    {
      title: "Order Management",
      description: "View and manage customer orders.",
      path: "/orders",
    },
  ];

  return (
    <>
      <div className="page-header welcome">
        <div>
          <h1>Marketplace Dashboard</h1>
          <p>Welcome to Group 3 Market.</p>
        </div>
      </div>

      <div className="panel">
        <h2>Online Marketplace Management System</h2>
        <p>
          Manage sellers, products, customers and orders
          from one application.
        </p>
      </div>

      <div className="panel panel-flush">
        <div className="areas">
          {areas.map((area) => (
            <Link
              key={area.path}
              className="area"
              to={area.path}
            >
              <h3>{area.title}</h3>
              <p>{area.description}</p>
            </Link>
          ))}
        </div>
      </div>
    </>
  );
}

// Temporary page until each team member adds their module.
function Placeholder({ title }) {
  return (
    <>
      <div className="page-header">
        <h1>{title}</h1>
      </div>

      <div className="panel empty">
        <h3>Coming soon</h3>
        <p>This module is currently under development.</p>

        <Link className="btn btn-primary" to="/">
          Back to dashboard
        </Link>
      </div>
    </>
  );
}

// Shared application layout and routes.
  function App() {
    const [email, setEmail] = useState("");

    // Clears authentication when the user logs out.
    function handleLogout() {
      clearApiCredentials();
      setEmail("");
    }

    if (!email) {
      return <Login onLogin={setEmail} />;
    }

    return (
    <BrowserRouter>
      <div className="app">
        <Sidebar email={email} onLogout={handleLogout} />

        <main className="main">
		<Routes>
		  <Route path="/" element={<Dashboard />} />

		  {/* Seller Management */}
		  <Route path="/sellers" element={<SellerList />} />

		  {/* Product Management */}
		  <Route path="/products" element={<ProductList />} />
		  <Route path="/products/new" element={<ProductForm />} />
		  <Route path="/products/edit/:id" element={<ProductForm />} />
		  <Route path="/products/:id" element={<ProductDetails />} />
		  <Route path="/products-by-seller" element={<ProductsBySeller />} />

		  {/* Customer Management */}
		  <Route path="/customers" element={<CustomerList />} />
		  <Route path="/customers/new" element={<CustomerForm />} />
		  <Route path="/customers/edit/:id" element={<CustomerForm />} />
		  <Route path="/customers/:id" element={<CustomerDetails />} />

		  {/* Order Management */}
		  <Route path="/orders/new" element={<OrderForm />} />
		  <Route path="/orders" element={<OrderList />} />
		  <Route path="/orders/:id" element={<OrderDetails />} />

		  {/* System Monitoring */}
		  <Route path="/activity" element={<ApiActivity />} />

		  {/* Page Not Found */}
		  <Route path="*" element={<Placeholder title="Page Not Found" />} />
		</Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}

export default App;