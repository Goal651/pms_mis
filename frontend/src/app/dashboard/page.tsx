"use client";

import React, { useState, useEffect, useCallback } from "react";
import { useRouter } from "next/navigation";

const BACKEND_URL = "http://localhost:8080";

// ─── Auth User ────────────────────────────────────────────────────────────────
interface AuthUser {
  token: string;
  userId: number;
  fullNames: string;
  email: string;
  role: string; // e.g. "ROLE_ADMIN"
}

// ─── Domain Types ─────────────────────────────────────────────────────────────
interface Customer {
  id?: number;
  fullNames: string;
  nationalId: string;
  email: string;
  phoneNumber: string;
  address: string;
  status?: "ACTIVE" | "INACTIVE";
  createdAt?: string;
}

interface Meter {
  id?: number;
  meterNumber: string;
  meterType: "WATER" | "ELECTRICITY";
  installationDate: string;
  status?: "ACTIVE" | "INACTIVE";
  customerId: number;
  customerName?: string;
}

interface MeterReading {
  id?: number;
  meterId: number;
  meterNumber?: string;
  previousReading: number;
  currentReading: number;
  consumption?: number;
  readingDate: string;
  readingMonth?: number;
  readingYear?: number;
}

interface Bill {
  id: number;
  billReference: string;
  customerId: number;
  customerName: string;
  meterNumber: string;
  billingMonth: number;
  billingYear: number;
  consumption: number;
  consumptionCharges: number;
  fixedCharge: number;
  vatAmount: number;
  totalAmount: number;
  amountPaid: number;
  outstandingBalance: number;
  status: "UNPAID" | "PARTIALLY_PAID" | "PAID" | "OVERDUE";
  dueDate: string;
  approved: boolean;
  createdAt: string;
}

interface Payment {
  id: number;
  billId: number;
  billReference: string;
  amountPaid: number;
  paymentMethod: string;
  paymentDate: string;
}

interface Tariff {
  id?: number;
  name: string;
  meterType: "WATER" | "ELECTRICITY";
  tariffType: "FLAT" | "TIER_BASED";
  ratePerUnit: number;
  fixedCharge: number;
  vatPercentage: number;
  latePaymentPenalty: number;
  effectiveFrom: string;
  effectiveTo?: string;
  active?: boolean;
}

interface SystemUser {
  id: number;
  fullNames: string;
  email: string;
  phoneNumber: string;
  role: string;
  status: string;
}

// ─── Helpers ──────────────────────────────────────────────────────────────────
const MONTHS = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];

function billStatusClass(status: string) {
  switch (status) {
    case "PAID": return "badge-paid";
    case "UNPAID": return "badge-unpaid";
    case "OVERDUE": return "badge-overdue";
    case "PARTIALLY_PAID": return "badge-partially-paid";
    default: return "badge-inactive";
  }
}

// ─── Component ────────────────────────────────────────────────────────────────
export default function DashboardPage() {
  const router = useRouter();
  const [user, setUser] = useState<AuthUser | null>(null);
  const [activeTab, setActiveTab] = useState("customers");

  // Domain data
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [meters, setMeters] = useState<Meter[]>([]);
  const [readings, setReadings] = useState<MeterReading[]>([]);
  const [bills, setBills] = useState<Bill[]>([]);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [tariffs, setTariffs] = useState<Tariff[]>([]);
  const [users, setUsers] = useState<SystemUser[]>([]);

  // My bills (CUSTOMER)
  const [myBills, setMyBills] = useState<Bill[]>([]);

  // Modal / form state
  const [customerModal, setCustomerModal] = useState(false);
  const [editingCustomer, setEditingCustomer] = useState<Customer | null>(null);
  const [customerForm, setCustomerForm] = useState<Customer>({ fullNames: "", nationalId: "", email: "", phoneNumber: "", address: "" });

  const [meterModal, setMeterModal] = useState(false);
  const [editingMeter, setEditingMeter] = useState<Meter | null>(null);
  const [meterForm, setMeterForm] = useState<Meter>({ meterNumber: "", meterType: "WATER", installationDate: "", customerId: 0 });

  const [readingModal, setReadingModal] = useState(false);
  const [readingForm, setReadingForm] = useState<MeterReading>({ meterId: 0, previousReading: 0, currentReading: 0, readingDate: "" });

  const [tariffModal, setTariffModal] = useState(false);
  const [tariffForm, setTariffForm] = useState<Tariff>({ name: "", meterType: "WATER", tariffType: "FLAT", ratePerUnit: 0, fixedCharge: 0, vatPercentage: 18, latePaymentPenalty: 0, effectiveFrom: "" });

  const [paymentModal, setPaymentModal] = useState<Bill | null>(null);
  const [paymentForm, setPaymentForm] = useState({ billReference: "", amountPaid: 0, paymentMethod: "CASH" as string, paymentDate: new Date().toISOString().slice(0, 10) });

  const [registerModal, setRegisterModal] = useState(false);
  const [registerForm, setRegisterForm] = useState({ fullNames: "", email: "", phoneNumber: "", password: "", role: "ROLE_OPERATOR" });

  const [billDetailModal, setBillDetailModal] = useState<Bill | null>(null);

  const [toast, setToast] = useState<{ message: string; type: "success" | "error" | "info" } | null>(null);

  const showToast = (message: string, type: "success" | "error" | "info" = "success") => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 4000);
  };

  // ─── Auth ──────────────────────────────────────────────────────────────────
  useEffect(() => {
    const saved = localStorage.getItem("ubs_user");
    if (!saved) {
      router.push("/login");
      return;
    }
    const parsed: AuthUser = JSON.parse(saved);
    setUser(parsed);
    // set default tab per role
    if (parsed.role === "ROLE_CUSTOMER") {
      setActiveTab("my-bills");
    } else if (parsed.role === "ROLE_FINANCE") {
      setActiveTab("bills");
    } else if (parsed.role === "ROLE_OPERATOR") {
      setActiveTab("customers");
    } else {
      setActiveTab("customers");
    }
  }, [router]);

  const handleLogout = () => {
    localStorage.removeItem("ubs_user");
    router.push("/login");
  };

  // ─── API Helper ────────────────────────────────────────────────────────────
  const apiFetch = useCallback(async (endpoint: string, options: RequestInit = {}) => {
    const saved = localStorage.getItem("ubs_user");
    if (!saved) return null;
    const token = JSON.parse(saved).token;
    const headers = {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
      ...(options.headers || {}),
    };
    try {
      const res = await fetch(`${BACKEND_URL}${endpoint}`, { ...options, headers });
      const data = await res.json();
      if (!res.ok) throw new Error(data.message || "Request failed");
      return data;
    } catch (err: unknown) {
      showToast(err instanceof Error ? err.message : "Network error", "error");
      return null;
    }
  }, []);

  // ─── Fetch on tab change ───────────────────────────────────────────────────
  useEffect(() => {
    if (!user) return;
    const role = user.role;

    if (activeTab === "customers" && ["ROLE_ADMIN","ROLE_OPERATOR","ROLE_FINANCE"].includes(role)) fetchCustomers();
    if (activeTab === "meters" && ["ROLE_ADMIN","ROLE_OPERATOR","ROLE_FINANCE"].includes(role)) fetchMeters();
    if (activeTab === "readings" && ["ROLE_ADMIN","ROLE_OPERATOR","ROLE_FINANCE"].includes(role)) fetchReadings();
    if (activeTab === "bills" && ["ROLE_ADMIN","ROLE_FINANCE"].includes(role)) fetchBills();
    if (activeTab === "payments" && ["ROLE_ADMIN","ROLE_FINANCE"].includes(role)) fetchPayments();
    if (activeTab === "tariffs" && ["ROLE_ADMIN","ROLE_FINANCE"].includes(role)) fetchTariffs();
    if (activeTab === "users" && role === "ROLE_ADMIN") fetchUsers();
    if (activeTab === "my-bills" && role === "ROLE_CUSTOMER") fetchMyBills();
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeTab, user]);

  // ─── Customers ─────────────────────────────────────────────────────────────
  const fetchCustomers = async () => {
    const data = await apiFetch("/api/customers");
    if (data?.success) setCustomers(data.data);
  };

  const saveCustomer = async (e: React.FormEvent) => {
    e.preventDefault();
    const isEdit = !!editingCustomer?.id;
    const url = isEdit ? `/api/customers/${editingCustomer?.id}` : "/api/customers";
    const data = await apiFetch(url, { method: isEdit ? "PUT" : "POST", body: JSON.stringify(customerForm) });
    if (data?.success) {
      showToast(`Customer ${isEdit ? "updated" : "registered"} successfully`);
      setCustomerModal(false);
      fetchCustomers();
    }
  };

  const openCreateCustomer = () => {
    setEditingCustomer(null);
    setCustomerForm({ fullNames: "", nationalId: "", email: "", phoneNumber: "", address: "" });
    setCustomerModal(true);
  };

  const openEditCustomer = (c: Customer) => {
    setEditingCustomer(c);
    setCustomerForm({ fullNames: c.fullNames, nationalId: c.nationalId, email: c.email, phoneNumber: c.phoneNumber, address: c.address });
    setCustomerModal(true);
  };

  const toggleCustomerStatus = async (c: Customer) => {
    const next = c.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    const data = await apiFetch(`/api/customers/${c.id}/status?status=${next}`, { method: "PATCH" });
    if (data?.success) { showToast(`Customer ${next.toLowerCase()}`); fetchCustomers(); }
  };

  // ─── Meters ────────────────────────────────────────────────────────────────
  const fetchMeters = async () => {
    const data = await apiFetch("/api/meters");
    if (data?.success) setMeters(data.data);
  };

  const saveMeter = async (e: React.FormEvent) => {
    e.preventDefault();
    const isEdit = !!editingMeter?.id;
    const url = isEdit ? `/api/meters/${editingMeter?.id}` : "/api/meters";
    const data = await apiFetch(url, { method: isEdit ? "PUT" : "POST", body: JSON.stringify(meterForm) });
    if (data?.success) {
      showToast(`Meter ${isEdit ? "updated" : "registered"}`);
      setMeterModal(false);
      fetchMeters();
    }
  };

  const openCreateMeter = () => {
    setEditingMeter(null);
    setMeterForm({ meterNumber: "", meterType: "WATER", installationDate: "", customerId: customers[0]?.id || 0 });
    setMeterModal(true);
  };

  const openEditMeter = (m: Meter) => {
    setEditingMeter(m);
    setMeterForm({ meterNumber: m.meterNumber, meterType: m.meterType, installationDate: m.installationDate, customerId: m.customerId });
    setMeterModal(true);
  };

  const toggleMeterStatus = async (m: Meter) => {
    const next = m.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    const data = await apiFetch(`/api/meters/${m.id}/status?status=${next}`, { method: "PATCH" });
    if (data?.success) { showToast(`Meter ${next.toLowerCase()}`); fetchMeters(); }
  };

  // ─── Meter Readings ────────────────────────────────────────────────────────
  const fetchReadings = async () => {
    const data = await apiFetch("/api/meter-readings");
    if (data?.success) setReadings(data.data);
  };

  const saveReading = async (e: React.FormEvent) => {
    e.preventDefault();
    const data = await apiFetch("/api/meter-readings", { method: "POST", body: JSON.stringify(readingForm) });
    if (data?.success) {
      showToast("Meter reading captured");
      setReadingModal(false);
      fetchReadings();
    }
  };

  // ─── Bills ─────────────────────────────────────────────────────────────────
  const fetchBills = async () => {
    const data = await apiFetch("/api/bills");
    if (data?.success) setBills(data.data);
  };

  const generateBill = async (readingId: number) => {
    const data = await apiFetch(`/api/bills/generate/${readingId}`, { method: "POST" });
    if (data?.success) { showToast("Bill generated"); fetchBills(); }
  };

  const approveBill = async (billId: number) => {
    const data = await apiFetch(`/api/bills/${billId}/approve`, { method: "PATCH" });
    if (data?.success) { showToast("Bill approved"); fetchBills(); }
  };

  // My bills (CUSTOMER)
  const fetchMyBills = async () => {
    if (!user) return;
    const data = await apiFetch(`/api/bills/customer/${user.userId}`);
    if (data?.success) setMyBills(data.data);
  };

  // ─── Payments ──────────────────────────────────────────────────────────────
  const fetchPayments = async () => {
    const data = await apiFetch("/api/payments");
    if (data?.success) setPayments(data.data);
  };

  const openPaymentModal = (bill: Bill) => {
    setPaymentForm({ billReference: bill.billReference, amountPaid: bill.outstandingBalance, paymentMethod: "CASH", paymentDate: new Date().toISOString().slice(0, 10) });
    setPaymentModal(bill);
  };

  const savePayment = async (e: React.FormEvent) => {
    e.preventDefault();
    const data = await apiFetch("/api/payments", { method: "POST", body: JSON.stringify(paymentForm) });
    if (data?.success) {
      showToast("Payment recorded");
      setPaymentModal(null);
      fetchBills();
      fetchPayments();
    }
  };

  // ─── Tariffs ───────────────────────────────────────────────────────────────
  const fetchTariffs = async () => {
    const data = await apiFetch("/api/tariffs");
    if (data?.success) setTariffs(data.data);
  };

  const saveTariff = async (e: React.FormEvent) => {
    e.preventDefault();
    const data = await apiFetch("/api/tariffs", { method: "POST", body: JSON.stringify(tariffForm) });
    if (data?.success) {
      showToast("Tariff created");
      setTariffModal(false);
      fetchTariffs();
    }
  };

  const deactivateTariff = async (id: number) => {
    if (!confirm("Deactivate this tariff?")) return;
    const data = await apiFetch(`/api/tariffs/${id}/deactivate`, { method: "PATCH" });
    if (data?.success) { showToast("Tariff deactivated"); fetchTariffs(); }
  };

  // ─── Users ─────────────────────────────────────────────────────────────────
  const fetchUsers = async () => {
    const data = await apiFetch("/api/users");
    if (data?.success) setUsers(data.data);
  };

  const registerUser = async (e: React.FormEvent) => {
    e.preventDefault();
    const data = await apiFetch("/api/auth/register", { method: "POST", body: JSON.stringify(registerForm) });
    if (data?.success) {
      showToast("User registered successfully");
      setRegisterModal(false);
      fetchUsers();
    }
  };

  const toggleUserStatus = async (u: SystemUser) => {
    const next = u.status === "ACTIVE" ? "DISABLED" : "ACTIVE";
    const data = await apiFetch(`/api/users/${u.id}/status?status=${next}`, { method: "PATCH" });
    if (data?.success) { showToast(`User ${next.toLowerCase()}`); fetchUsers(); }
  };

  const deleteUser = async (id: number) => {
    if (!confirm("Delete this user permanently?")) return;
    const data = await apiFetch(`/api/users/${id}`, { method: "DELETE" });
    if (data?.success) { showToast("User deleted"); fetchUsers(); }
  };

  if (!user) return null;

  const isAdmin = user.role === "ROLE_ADMIN";
  const isFinance = user.role === "ROLE_FINANCE";
  const isOperator = user.role === "ROLE_OPERATOR";
  const isCustomer = user.role === "ROLE_CUSTOMER";

  return (
    <>
      {/* ── HEADER ────────────────────────────────────────────────────────── */}
      <header>
        <div className="app-title">
          <span>⚡</span> Utility Billing System
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: "1.5rem" }}>
          <span style={{ fontSize: "0.9rem", color: "var(--text-muted)" }}>
            Signed in as:{" "}
            <strong style={{ color: "#fff" }}>{user.fullNames}</strong>{" "}
            <span className="badge" style={{ marginLeft: "0.5rem", background: "rgba(79,70,229,0.15)", color: "var(--primary)", border: "1px solid rgba(79,70,229,0.3)", fontSize: "0.7rem" }}>
              {user.role.replace("ROLE_", "")}
            </span>
          </span>
          <button className="btn btn-secondary" style={{ padding: "0.5rem 1rem" }} onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      <main>
        {/* Toast */}
        {toast && (
          <div className={`toast toast-${toast.type}`}>
            <span>{toast.type === "success" ? "✅" : toast.type === "error" ? "❌" : "ℹ️"}</span>
            {toast.message}
          </div>
        )}

        <div className="dashboard-grid">
          {/* ── SIDEBAR ─────────────────────────────────────────────────── */}
          <aside className="glass sidebar">
            <div style={{ fontSize: "0.75rem", color: "var(--text-muted)", padding: "0 0.5rem 0.75rem", textTransform: "uppercase", fontWeight: 700, letterSpacing: "0.08em" }}>
              Navigation
            </div>

            {/* Operator + Admin */}
            {(isAdmin || isOperator) && (
              <>
                <button className={`sidebar-btn ${activeTab === "customers" ? "active" : ""}`} onClick={() => setActiveTab("customers")}>
                  👥 Customers
                </button>
                <button className={`sidebar-btn ${activeTab === "meters" ? "active" : ""}`} onClick={() => setActiveTab("meters")}>
                  🔌 Meters
                </button>
                <button className={`sidebar-btn ${activeTab === "readings" ? "active" : ""}`} onClick={() => setActiveTab("readings")}>
                  📊 Meter Readings
                </button>
              </>
            )}

            {/* Finance */}
            {isFinance && (
              <>
                <button className={`sidebar-btn ${activeTab === "customers" ? "active" : ""}`} onClick={() => setActiveTab("customers")}>
                  👥 Customers
                </button>
                <button className={`sidebar-btn ${activeTab === "meters" ? "active" : ""}`} onClick={() => setActiveTab("meters")}>
                  🔌 Meters
                </button>
                <button className={`sidebar-btn ${activeTab === "readings" ? "active" : ""}`} onClick={() => setActiveTab("readings")}>
                  📊 Meter Readings
                </button>
              </>
            )}

            {/* Bills & Payments */}
            {(isAdmin || isFinance) && (
              <>
                <button className={`sidebar-btn ${activeTab === "bills" ? "active" : ""}`} onClick={() => setActiveTab("bills")}>
                  🧾 Bills
                </button>
                <button className={`sidebar-btn ${activeTab === "payments" ? "active" : ""}`} onClick={() => setActiveTab("payments")}>
                  💳 Payments
                </button>
                <button className={`sidebar-btn ${activeTab === "tariffs" ? "active" : ""}`} onClick={() => setActiveTab("tariffs")}>
                  📋 Tariffs
                </button>
              </>
            )}

            {/* Admin-only */}
            {isAdmin && (
              <button className={`sidebar-btn ${activeTab === "users" ? "active" : ""}`} onClick={() => setActiveTab("users")}>
                🛡️ System Users
              </button>
            )}

            {/* Customer self-service */}
            {isCustomer && (
              <button className={`sidebar-btn ${activeTab === "my-bills" ? "active" : ""}`} onClick={() => setActiveTab("my-bills")}>
                🧾 My Bills
              </button>
            )}
          </aside>

          {/* ── CONTENT ─────────────────────────────────────────────────── */}
          <div className="content-area">

            {/* ════════ TAB: CUSTOMERS ════════ */}
            {activeTab === "customers" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Customers</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>Registered utility customers</p>
                  </div>
                  {(isAdmin || isOperator) && (
                    <button className="btn btn-primary" onClick={openCreateCustomer}>+ Register Customer</button>
                  )}
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th><th>Full Names</th><th>National ID</th><th>Email</th><th>Phone</th><th>Address</th><th>Status</th>
                        {(isAdmin || isOperator) && <th>Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {customers.length === 0 && (
                        <tr><td colSpan={8} style={{ textAlign: "center", color: "var(--text-muted)" }}>No customers found</td></tr>
                      )}
                      {customers.map((c) => (
                        <tr key={c.id}>
                          <td style={{ fontWeight: 600 }}>{c.id}</td>
                          <td>{c.fullNames}</td>
                          <td style={{ fontFamily: "monospace" }}>{c.nationalId}</td>
                          <td>{c.email}</td>
                          <td>{c.phoneNumber}</td>
                          <td>{c.address}</td>
                          <td>
                            <span className={`badge ${c.status === "ACTIVE" ? "badge-active" : "badge-inactive"}`}>{c.status}</span>
                          </td>
                          {(isAdmin || isOperator) && (
                            <td>
                              <div style={{ display: "flex", gap: "0.5rem" }}>
                                <button className="btn btn-secondary" style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => openEditCustomer(c)}>Edit</button>
                                {isAdmin && (
                                  <button className={`btn ${c.status === "ACTIVE" ? "btn-danger" : "btn-success"}`} style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => toggleCustomerStatus(c)}>
                                    {c.status === "ACTIVE" ? "Deactivate" : "Activate"}
                                  </button>
                                )}
                              </div>
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: METERS ════════ */}
            {activeTab === "meters" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Meters</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>Water and electricity meters</p>
                  </div>
                  {(isAdmin || isOperator) && (
                    <button className="btn btn-primary" onClick={openCreateMeter}>+ Register Meter</button>
                  )}
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th><th>Meter Number</th><th>Type</th><th>Customer</th><th>Installed</th><th>Status</th>
                        {(isAdmin || isOperator) && <th>Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {meters.length === 0 && (
                        <tr><td colSpan={7} style={{ textAlign: "center", color: "var(--text-muted)" }}>No meters found</td></tr>
                      )}
                      {meters.map((m) => (
                        <tr key={m.id}>
                          <td style={{ fontWeight: 600 }}>{m.id}</td>
                          <td style={{ fontFamily: "monospace" }}>{m.meterNumber}</td>
                          <td>
                            <span className="badge" style={{ background: m.meterType === "WATER" ? "rgba(6,182,212,0.15)" : "rgba(245,158,11,0.15)", color: m.meterType === "WATER" ? "var(--accent)" : "var(--warning)", border: `1px solid ${m.meterType === "WATER" ? "rgba(6,182,212,0.3)" : "rgba(245,158,11,0.3)"}` }}>
                              {m.meterType === "WATER" ? "💧 WATER" : "⚡ ELECTRICITY"}
                            </span>
                          </td>
                          <td>{m.customerName || m.customerId}</td>
                          <td>{m.installationDate}</td>
                          <td>
                            <span className={`badge ${m.status === "ACTIVE" ? "badge-active" : "badge-inactive"}`}>{m.status}</span>
                          </td>
                          {(isAdmin || isOperator) && (
                            <td>
                              <div style={{ display: "flex", gap: "0.5rem" }}>
                                <button className="btn btn-secondary" style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => openEditMeter(m)}>Edit</button>
                                {isAdmin && (
                                  <button className={`btn ${m.status === "ACTIVE" ? "btn-danger" : "btn-success"}`} style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => toggleMeterStatus(m)}>
                                    {m.status === "ACTIVE" ? "Deactivate" : "Activate"}
                                  </button>
                                )}
                              </div>
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: METER READINGS ════════ */}
            {activeTab === "readings" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Meter Readings</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>Monthly consumption readings per meter</p>
                  </div>
                  <div style={{ display: "flex", gap: "0.75rem" }}>
                    {(isAdmin || isOperator) && (
                      <button className="btn btn-primary" onClick={() => setReadingModal(true)}>+ Capture Reading</button>
                    )}
                    {(isAdmin || isFinance) && (
                      <button className="btn btn-secondary" onClick={() => setActiveTab("bills")}>Generate Bills →</button>
                    )}
                  </div>
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th><th>Meter</th><th>Prev Reading</th><th>Curr Reading</th><th>Consumption</th><th>Date</th><th>Period</th>
                        {(isAdmin || isFinance) && <th>Bill</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {readings.length === 0 && (
                        <tr><td colSpan={8} style={{ textAlign: "center", color: "var(--text-muted)" }}>No readings captured yet</td></tr>
                      )}
                      {readings.map((r) => (
                        <tr key={r.id}>
                          <td style={{ fontWeight: 600 }}>{r.id}</td>
                          <td style={{ fontFamily: "monospace" }}>{r.meterNumber || r.meterId}</td>
                          <td>{r.previousReading?.toLocaleString()} u</td>
                          <td>{r.currentReading?.toLocaleString()} u</td>
                          <td style={{ color: "var(--accent)", fontWeight: 600 }}>{r.consumption?.toLocaleString()} u</td>
                          <td>{r.readingDate}</td>
                          <td>{r.readingMonth && r.readingYear ? `${MONTHS[(r.readingMonth || 1) - 1]} ${r.readingYear}` : "-"}</td>
                          {(isAdmin || isFinance) && (
                            <td>
                              <button className="btn btn-primary" style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => generateBill(r.id!)}>
                                Generate Bill
                              </button>
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: BILLS ════════ */}
            {activeTab === "bills" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Bills</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>All generated utility bills</p>
                  </div>
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Reference</th><th>Customer</th><th>Meter</th><th>Period</th><th>Consumption</th><th>Total</th><th>Paid</th><th>Outstanding</th><th>Status</th><th>Approved</th><th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {bills.length === 0 && (
                        <tr><td colSpan={11} style={{ textAlign: "center", color: "var(--text-muted)" }}>No bills found. Generate from Meter Readings tab.</td></tr>
                      )}
                      {bills.map((b) => (
                        <tr key={b.id}>
                          <td style={{ fontFamily: "monospace", fontWeight: 600, fontSize: "0.8rem" }}>{b.billReference}</td>
                          <td>{b.customerName}</td>
                          <td style={{ fontFamily: "monospace", fontSize: "0.85rem" }}>{b.meterNumber}</td>
                          <td>{MONTHS[(b.billingMonth || 1) - 1]} {b.billingYear}</td>
                          <td>{b.consumption?.toLocaleString()} u</td>
                          <td style={{ fontWeight: 600 }}>{b.totalAmount?.toLocaleString()} RWF</td>
                          <td style={{ color: "var(--success)" }}>{b.amountPaid?.toLocaleString()} RWF</td>
                          <td style={{ color: b.outstandingBalance > 0 ? "var(--danger)" : "var(--success)" }}>{b.outstandingBalance?.toLocaleString()} RWF</td>
                          <td><span className={`badge ${billStatusClass(b.status)}`}>{b.status}</span></td>
                          <td>
                            <span className={`badge ${b.approved ? "badge-active" : "badge-inactive"}`}>{b.approved ? "Yes" : "No"}</span>
                          </td>
                          <td>
                            <div style={{ display: "flex", gap: "0.4rem", flexWrap: "wrap" }}>
                              <button className="btn btn-secondary" style={{ padding: "0.3rem 0.65rem", fontSize: "0.8rem" }} onClick={() => setBillDetailModal(b)}>Detail</button>
                              {!b.approved && isAdmin && (
                                <button className="btn btn-success" style={{ padding: "0.3rem 0.65rem", fontSize: "0.8rem" }} onClick={() => approveBill(b.id)}>Approve</button>
                              )}
                              {b.approved && b.status !== "PAID" && (isAdmin || isFinance) && (
                                <button className="btn btn-primary" style={{ padding: "0.3rem 0.65rem", fontSize: "0.8rem" }} onClick={() => openPaymentModal(b)}>Pay</button>
                              )}
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: PAYMENTS ════════ */}
            {activeTab === "payments" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ marginBottom: "1.5rem" }}>
                  <h2>Payment Records</h2>
                  <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>All recorded payment transactions</p>
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th><th>Bill Reference</th><th>Amount Paid</th><th>Method</th><th>Date</th>
                      </tr>
                    </thead>
                    <tbody>
                      {payments.length === 0 && (
                        <tr><td colSpan={5} style={{ textAlign: "center", color: "var(--text-muted)" }}>No payments recorded yet</td></tr>
                      )}
                      {payments.map((p) => (
                        <tr key={p.id}>
                          <td style={{ fontWeight: 600 }}>{p.id}</td>
                          <td style={{ fontFamily: "monospace" }}>{p.billReference}</td>
                          <td style={{ color: "var(--success)", fontWeight: 600 }}>{p.amountPaid?.toLocaleString()} RWF</td>
                          <td><span className="badge badge-active">{p.paymentMethod}</span></td>
                          <td>{p.paymentDate}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: TARIFFS ════════ */}
            {activeTab === "tariffs" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Tariffs</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>Rate configurations per meter type</p>
                  </div>
                  {isAdmin && (
                    <button className="btn btn-primary" onClick={() => setTariffModal(true)}>+ Create Tariff</button>
                  )}
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Name</th><th>Meter Type</th><th>Tariff Type</th><th>Rate/Unit</th><th>Fixed Charge</th><th>VAT %</th><th>Penalty</th><th>From</th><th>Active</th>
                        {isAdmin && <th>Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {tariffs.length === 0 && (
                        <tr><td colSpan={10} style={{ textAlign: "center", color: "var(--text-muted)" }}>No tariffs configured</td></tr>
                      )}
                      {tariffs.map((t) => (
                        <tr key={t.id}>
                          <td style={{ fontWeight: 600 }}>{t.name}</td>
                          <td>
                            <span className="badge" style={{ background: t.meterType === "WATER" ? "rgba(6,182,212,0.15)" : "rgba(245,158,11,0.15)", color: t.meterType === "WATER" ? "var(--accent)" : "var(--warning)", border: `1px solid ${t.meterType === "WATER" ? "rgba(6,182,212,0.3)" : "rgba(245,158,11,0.3)"}` }}>
                              {t.meterType}
                            </span>
                          </td>
                          <td>{t.tariffType}</td>
                          <td>{t.ratePerUnit?.toLocaleString()} RWF</td>
                          <td>{t.fixedCharge?.toLocaleString()} RWF</td>
                          <td>{t.vatPercentage}%</td>
                          <td>{t.latePaymentPenalty?.toLocaleString()} RWF</td>
                          <td>{t.effectiveFrom}</td>
                          <td><span className={`badge ${t.active ? "badge-active" : "badge-inactive"}`}>{t.active ? "Active" : "Inactive"}</span></td>
                          {isAdmin && (
                            <td>
                              {t.active && (
                                <button className="btn btn-danger" style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => deactivateTariff(t.id!)}>
                                  Deactivate
                                </button>
                              )}
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: SYSTEM USERS ════════ */}
            {activeTab === "users" && isAdmin && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>System Users</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>Staff accounts and access roles</p>
                  </div>
                  <button className="btn btn-primary" onClick={() => setRegisterModal(true)}>+ Register User</button>
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th><th>Full Names</th><th>Email</th><th>Phone</th><th>Role</th><th>Status</th><th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {users.length === 0 && (
                        <tr><td colSpan={7} style={{ textAlign: "center", color: "var(--text-muted)" }}>No users found</td></tr>
                      )}
                      {users.map((u) => (
                        <tr key={u.id}>
                          <td style={{ fontWeight: 600 }}>{u.id}</td>
                          <td>{u.fullNames}</td>
                          <td>{u.email}</td>
                          <td>{u.phoneNumber}</td>
                          <td>
                            <span className="badge" style={{ background: "rgba(79,70,229,0.15)", color: "var(--primary)", border: "1px solid rgba(79,70,229,0.3)" }}>
                              {u.role?.replace("ROLE_", "")}
                            </span>
                          </td>
                          <td><span className={`badge ${u.status === "ACTIVE" ? "badge-active" : "badge-inactive"}`}>{u.status}</span></td>
                          <td>
                            <div style={{ display: "flex", gap: "0.5rem" }}>
                              <button className={`btn ${u.status === "ACTIVE" ? "btn-danger" : "btn-success"}`} style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => toggleUserStatus(u)}>
                                {u.status === "ACTIVE" ? "Disable" : "Enable"}
                              </button>
                              <button className="btn btn-danger" style={{ padding: "0.3rem 0.7rem", fontSize: "0.82rem" }} onClick={() => deleteUser(u.id)}>
                                Delete
                              </button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════════ TAB: MY BILLS (CUSTOMER) ════════ */}
            {activeTab === "my-bills" && isCustomer && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ marginBottom: "1.5rem" }}>
                  <h2>My Bills</h2>
                  <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>Your utility bills and payment status</p>
                </div>
                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Reference</th><th>Meter</th><th>Period</th><th>Total</th><th>Paid</th><th>Outstanding</th><th>Due Date</th><th>Status</th><th>Detail</th>
                      </tr>
                    </thead>
                    <tbody>
                      {myBills.length === 0 && (
                        <tr><td colSpan={9} style={{ textAlign: "center", color: "var(--text-muted)" }}>No bills found for your account</td></tr>
                      )}
                      {myBills.map((b) => (
                        <tr key={b.id}>
                          <td style={{ fontFamily: "monospace", fontWeight: 600, fontSize: "0.8rem" }}>{b.billReference}</td>
                          <td style={{ fontFamily: "monospace" }}>{b.meterNumber}</td>
                          <td>{MONTHS[(b.billingMonth || 1) - 1]} {b.billingYear}</td>
                          <td style={{ fontWeight: 600 }}>{b.totalAmount?.toLocaleString()} RWF</td>
                          <td style={{ color: "var(--success)" }}>{b.amountPaid?.toLocaleString()} RWF</td>
                          <td style={{ color: b.outstandingBalance > 0 ? "var(--danger)" : "var(--success)", fontWeight: 600 }}>{b.outstandingBalance?.toLocaleString()} RWF</td>
                          <td>{b.dueDate}</td>
                          <td><span className={`badge ${billStatusClass(b.status)}`}>{b.status}</span></td>
                          <td>
                            <button className="btn btn-secondary" style={{ padding: "0.3rem 0.65rem", fontSize: "0.8rem" }} onClick={() => setBillDetailModal(b)}>View</button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

          </div>{/* end content-area */}
        </div>{/* end dashboard-grid */}
      </main>

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: CUSTOMER FORM                                               */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {customerModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>{editingCustomer ? "Edit Customer" : "Register New Customer"}</h3>
            <form onSubmit={saveCustomer} style={{ marginTop: "1.5rem" }}>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group" style={{ gridColumn: "1 / -1" }}>
                  <label htmlFor="c-fullnames">Full Names</label>
                  <input id="c-fullnames" type="text" required value={customerForm.fullNames} onChange={(e) => setCustomerForm({ ...customerForm, fullNames: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="c-nid">National ID</label>
                  <input id="c-nid" type="text" required value={customerForm.nationalId} onChange={(e) => setCustomerForm({ ...customerForm, nationalId: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="c-email">Email</label>
                  <input id="c-email" type="email" required value={customerForm.email} onChange={(e) => setCustomerForm({ ...customerForm, email: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="c-phone">Phone Number</label>
                  <input id="c-phone" type="text" required value={customerForm.phoneNumber} onChange={(e) => setCustomerForm({ ...customerForm, phoneNumber: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="c-address">Address</label>
                  <input id="c-address" type="text" required value={customerForm.address} onChange={(e) => setCustomerForm({ ...customerForm, address: e.target.value })} />
                </div>
              </div>
              <div style={{ display: "flex", gap: "1rem", marginTop: "1.5rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setCustomerModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>Save</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: METER FORM                                                   */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {meterModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>{editingMeter ? "Edit Meter" : "Register New Meter"}</h3>
            <form onSubmit={saveMeter} style={{ marginTop: "1.5rem" }}>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group">
                  <label htmlFor="m-number">Meter Number</label>
                  <input id="m-number" type="text" required value={meterForm.meterNumber} onChange={(e) => setMeterForm({ ...meterForm, meterNumber: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="m-type">Meter Type</label>
                  <select id="m-type" value={meterForm.meterType} onChange={(e) => setMeterForm({ ...meterForm, meterType: e.target.value as "WATER" | "ELECTRICITY" })}>
                    <option value="WATER">💧 WATER</option>
                    <option value="ELECTRICITY">⚡ ELECTRICITY</option>
                  </select>
                </div>
                <div className="form-group">
                  <label htmlFor="m-install">Installation Date</label>
                  <input id="m-install" type="date" required value={meterForm.installationDate} onChange={(e) => setMeterForm({ ...meterForm, installationDate: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="m-customer">Customer</label>
                  <select id="m-customer" value={meterForm.customerId} onChange={(e) => setMeterForm({ ...meterForm, customerId: parseInt(e.target.value) })}>
                    {customers.map((c) => <option key={c.id} value={c.id}>{c.fullNames}</option>)}
                  </select>
                </div>
              </div>
              <div style={{ display: "flex", gap: "1rem", marginTop: "1.5rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setMeterModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>Save</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: METER READING FORM                                           */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {readingModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>Capture Meter Reading</h3>
            <form onSubmit={saveReading} style={{ marginTop: "1.5rem" }}>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group" style={{ gridColumn: "1 / -1" }}>
                  <label htmlFor="r-meter">Meter</label>
                  <select id="r-meter" value={readingForm.meterId} onChange={(e) => setReadingForm({ ...readingForm, meterId: parseInt(e.target.value) })}>
                    <option value={0}>— select meter —</option>
                    {meters.map((m) => <option key={m.id} value={m.id}>{m.meterNumber} ({m.customerName || m.customerId})</option>)}
                  </select>
                </div>
                <div className="form-group">
                  <label htmlFor="r-prev">Previous Reading</label>
                  <input id="r-prev" type="number" step="0.01" required value={readingForm.previousReading} onChange={(e) => setReadingForm({ ...readingForm, previousReading: parseFloat(e.target.value) })} />
                </div>
                <div className="form-group">
                  <label htmlFor="r-curr">Current Reading</label>
                  <input id="r-curr" type="number" step="0.01" required value={readingForm.currentReading} onChange={(e) => setReadingForm({ ...readingForm, currentReading: parseFloat(e.target.value) })} />
                </div>
                <div className="form-group" style={{ gridColumn: "1 / -1" }}>
                  <label htmlFor="r-date">Reading Date</label>
                  <input id="r-date" type="date" required value={readingForm.readingDate} onChange={(e) => setReadingForm({ ...readingForm, readingDate: e.target.value })} />
                </div>
              </div>
              <div style={{ display: "flex", gap: "1rem", marginTop: "1.5rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setReadingModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>Save Reading</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: PAYMENT FORM                                                 */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {paymentModal && (
        <div className="modal-overlay">
          <div className="modal-content" style={{ maxWidth: "480px" }}>
            <h3>Record Payment</h3>
            <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginTop: "0.5rem" }}>
              Bill: <strong style={{ color: "#fff" }}>{paymentModal.billReference}</strong> — Outstanding:{" "}
              <strong style={{ color: "var(--danger)" }}>{paymentModal.outstandingBalance?.toLocaleString()} RWF</strong>
            </p>
            <form onSubmit={savePayment} style={{ marginTop: "1.5rem" }}>
              <div className="form-group">
                <label htmlFor="p-amount">Amount Paid (RWF)</label>
                <input id="p-amount" type="number" step="0.01" required value={paymentForm.amountPaid} onChange={(e) => setPaymentForm({ ...paymentForm, amountPaid: parseFloat(e.target.value) })} />
              </div>
              <div className="form-group">
                <label htmlFor="p-method">Payment Method</label>
                <select id="p-method" value={paymentForm.paymentMethod} onChange={(e) => setPaymentForm({ ...paymentForm, paymentMethod: e.target.value })}>
                  <option value="CASH">Cash</option>
                  <option value="BANK_TRANSFER">Bank Transfer</option>
                  <option value="MOBILE_MONEY">Mobile Money</option>
                  <option value="CHEQUE">Cheque</option>
                </select>
              </div>
              <div className="form-group" style={{ marginBottom: "1.5rem" }}>
                <label htmlFor="p-date">Payment Date</label>
                <input id="p-date" type="date" required value={paymentForm.paymentDate} onChange={(e) => setPaymentForm({ ...paymentForm, paymentDate: e.target.value })} />
              </div>
              <div style={{ display: "flex", gap: "1rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setPaymentModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>Record Payment</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: TARIFF FORM                                                  */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {tariffModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>Create New Tariff</h3>
            <form onSubmit={saveTariff} style={{ marginTop: "1.5rem" }}>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group" style={{ gridColumn: "1 / -1" }}>
                  <label htmlFor="t-name">Tariff Name</label>
                  <input id="t-name" type="text" required value={tariffForm.name} onChange={(e) => setTariffForm({ ...tariffForm, name: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="t-mtype">Meter Type</label>
                  <select id="t-mtype" value={tariffForm.meterType} onChange={(e) => setTariffForm({ ...tariffForm, meterType: e.target.value as "WATER" | "ELECTRICITY" })}>
                    <option value="WATER">💧 WATER</option>
                    <option value="ELECTRICITY">⚡ ELECTRICITY</option>
                  </select>
                </div>
                <div className="form-group">
                  <label htmlFor="t-ttype">Tariff Type</label>
                  <select id="t-ttype" value={tariffForm.tariffType} onChange={(e) => setTariffForm({ ...tariffForm, tariffType: e.target.value as "FLAT" | "TIER_BASED" })}>
                    <option value="FLAT">Flat</option>
                    <option value="TIER_BASED">Tier Based</option>
                  </select>
                </div>
                <div className="form-group">
                  <label htmlFor="t-rate">Rate per Unit (RWF)</label>
                  <input id="t-rate" type="number" step="0.01" required value={tariffForm.ratePerUnit} onChange={(e) => setTariffForm({ ...tariffForm, ratePerUnit: parseFloat(e.target.value) })} />
                </div>
                <div className="form-group">
                  <label htmlFor="t-fixed">Fixed Charge (RWF)</label>
                  <input id="t-fixed" type="number" step="0.01" required value={tariffForm.fixedCharge} onChange={(e) => setTariffForm({ ...tariffForm, fixedCharge: parseFloat(e.target.value) })} />
                </div>
                <div className="form-group">
                  <label htmlFor="t-vat">VAT (%)</label>
                  <input id="t-vat" type="number" step="0.01" required value={tariffForm.vatPercentage} onChange={(e) => setTariffForm({ ...tariffForm, vatPercentage: parseFloat(e.target.value) })} />
                </div>
                <div className="form-group">
                  <label htmlFor="t-penalty">Late Payment Penalty (RWF)</label>
                  <input id="t-penalty" type="number" step="0.01" required value={tariffForm.latePaymentPenalty} onChange={(e) => setTariffForm({ ...tariffForm, latePaymentPenalty: parseFloat(e.target.value) })} />
                </div>
                <div className="form-group" style={{ gridColumn: "1 / -1" }}>
                  <label htmlFor="t-from">Effective From (must be future)</label>
                  <input id="t-from" type="date" required value={tariffForm.effectiveFrom} onChange={(e) => setTariffForm({ ...tariffForm, effectiveFrom: e.target.value })} />
                </div>
              </div>
              <div style={{ display: "flex", gap: "1rem", marginTop: "1.5rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setTariffModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>Create Tariff</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: REGISTER USER                                                */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {registerModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>Register System User</h3>
            <form onSubmit={registerUser} style={{ marginTop: "1.5rem" }}>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group" style={{ gridColumn: "1 / -1" }}>
                  <label htmlFor="u-fullnames">Full Names</label>
                  <input id="u-fullnames" type="text" required value={registerForm.fullNames} onChange={(e) => setRegisterForm({ ...registerForm, fullNames: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="u-email">Email</label>
                  <input id="u-email" type="email" required value={registerForm.email} onChange={(e) => setRegisterForm({ ...registerForm, email: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="u-phone">Phone Number</label>
                  <input id="u-phone" type="text" required value={registerForm.phoneNumber} onChange={(e) => setRegisterForm({ ...registerForm, phoneNumber: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="u-password">Password</label>
                  <input id="u-password" type="password" required value={registerForm.password} onChange={(e) => setRegisterForm({ ...registerForm, password: e.target.value })} />
                </div>
                <div className="form-group">
                  <label htmlFor="u-role">Role</label>
                  <select id="u-role" value={registerForm.role} onChange={(e) => setRegisterForm({ ...registerForm, role: e.target.value })}>
                    <option value="ROLE_ADMIN">Admin</option>
                    <option value="ROLE_OPERATOR">Operator</option>
                    <option value="ROLE_FINANCE">Finance</option>
                    <option value="ROLE_CUSTOMER">Customer</option>
                  </select>
                </div>
              </div>
              <div style={{ display: "flex", gap: "1rem", marginTop: "1.5rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setRegisterModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>Register</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ═══════════════════════════════════════════════════════════════════ */}
      {/* MODAL: BILL DETAIL                                                  */}
      {/* ═══════════════════════════════════════════════════════════════════ */}
      {billDetailModal && (
        <div className="modal-overlay">
          <div className="modal-content" style={{ maxWidth: "560px", background: "#f3f4f6" }}>
            <div style={{ display: "flex", justifyContent: "space-between", marginBottom: "1rem" }}>
              <span style={{ color: "#374151", fontWeight: 700 }}>Bill Detail</span>
              <div style={{ display: "flex", gap: "0.75rem" }}>
                <button className="btn btn-primary" style={{ padding: "0.4rem 0.9rem", fontSize: "0.85rem" }} onClick={() => window.print()}>🖨️ Print</button>
                <button className="btn btn-secondary" style={{ padding: "0.4rem 0.9rem", fontSize: "0.85rem", color: "#374151", background: "rgba(0,0,0,0.08)" }} onClick={() => setBillDetailModal(null)}>Close</button>
              </div>
            </div>
            <div className="payslip-container">
              <div className="payslip-header">
                <h2>UTILITY BILLING SYSTEM</h2>
                <h3>BILL FOR {MONTHS[(billDetailModal.billingMonth || 1) - 1].toUpperCase()} {billDetailModal.billingYear}</h3>
              </div>
              <div className="payslip-meta">
                <div>
                  <p><strong>Reference:</strong> {billDetailModal.billReference}</p>
                  <p><strong>Customer:</strong> {billDetailModal.customerName}</p>
                  <p><strong>Meter:</strong> {billDetailModal.meterNumber}</p>
                </div>
                <div style={{ textAlign: "right" }}>
                  <p><strong>Status:</strong> {billDetailModal.status}</p>
                  <p><strong>Approved:</strong> {billDetailModal.approved ? "Yes" : "No"}</p>
                  <p><strong>Due Date:</strong> {billDetailModal.dueDate}</p>
                </div>
              </div>

              <div className="payslip-section-title">CHARGES</div>
              <div className="payslip-row"><span>Consumption ({billDetailModal.consumption?.toLocaleString()} units):</span><span>{billDetailModal.consumptionCharges?.toLocaleString()} RWF</span></div>
              <div className="payslip-row"><span>Fixed Charge:</span><span>{billDetailModal.fixedCharge?.toLocaleString()} RWF</span></div>
              <div className="payslip-row"><span>VAT:</span><span>{billDetailModal.vatAmount?.toLocaleString()} RWF</span></div>
              <div className="payslip-row payslip-total"><span>TOTAL AMOUNT:</span><span>{billDetailModal.totalAmount?.toLocaleString()} RWF</span></div>

              <div className="payslip-section-title">PAYMENT SUMMARY</div>
              <div className="payslip-row"><span>Amount Paid:</span><span>{billDetailModal.amountPaid?.toLocaleString()} RWF</span></div>
              <div className="payslip-row payslip-total" style={{ borderTop: "2px solid #111827", marginTop: "0.5rem" }}>
                <span>OUTSTANDING BALANCE:</span>
                <span>{billDetailModal.outstandingBalance?.toLocaleString()} RWF</span>
              </div>

              <div style={{ marginTop: "3rem", fontSize: "0.75rem", textAlign: "center", borderTop: "1px dashed #9ca3af", paddingTop: "1rem", color: "#6b7280" }}>
                System generated document — no signature required.
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Print style */}
      <style jsx global>{`
        @media print {
          body * { visibility: hidden; }
          .payslip-container, .payslip-container * { visibility: visible; }
          .payslip-container { position: absolute; left: 0; top: 0; width: 100%; }
        }
      `}</style>
    </>
  );
}
