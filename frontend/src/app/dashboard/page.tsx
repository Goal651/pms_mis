"use client";

/**
 * WASAC/REG Utility Billing System — Dashboard
 *
 * Role permissions (mirrors backend @PreAuthorize):
 * ─────────────────────────────────────────────────────────────────────────────
 * ROLE_ADMIN    : full access — manage users, tariffs, customers, meters,
 *                 approve bills, view everything
 * ROLE_OPERATOR : capture meter readings, view customers/meters/readings
 * ROLE_FINANCE  : view customers/meters/readings, generate+approve bills,
 *                 record payments, view tariffs
 * ROLE_CUSTOMER : view own bills and payment history only
 * ─────────────────────────────────────────────────────────────────────────────
 */

import React, { useState, useEffect, useCallback } from "react";
import { useRouter } from "next/navigation";

const API = "http://localhost:8080";

// ── Auth ──────────────────────────────────────────────────────────────────────
interface AuthUser {
  token: string;
  userId: number;
  fullNames: string;
  email: string;
  role: "ROLE_ADMIN" | "ROLE_OPERATOR" | "ROLE_FINANCE" | "ROLE_CUSTOMER";
}

// ── Domain Types ──────────────────────────────────────────────────────────────
interface Customer {
  id?: number;
  fullNames: string;
  nationalId: string;
  email: string;
  phoneNumber: string;
  address: string;
  status?: "ACTIVE" | "INACTIVE";
  userId?: number;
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
  billReference: string;
  amountPaid: number;
  paymentMethod: string;
  paymentDate: string;
  remainingBalance: number;
  billStatus: string;
  createdAt: string;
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
  createdAt?: string;
}

interface SystemUser {
  id: number;
  fullNames: string;
  email: string;
  phoneNumber: string;
  role: string;
  status: string;
}

// ── Helpers ───────────────────────────────────────────────────────────────────
const MONTHS = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];

function billBadge(s: string) {
  if (s === "PAID") return "badge-paid";
  if (s === "OVERDUE") return "badge-overdue";
  if (s === "PARTIALLY_PAID") return "badge-partially-paid";
  return "badge-unpaid";
}

function fmt(n?: number) {
  if (n == null) return "—";
  return n.toLocaleString();
}

const TODAY = new Date().toISOString().slice(0, 10);

// ─────────────────────────────────────────────────────────────────────────────
export default function DashboardPage() {
  const router = useRouter();
  const [user, setUser] = useState<AuthUser | null>(null);
  const [tab, setTab] = useState("customers");

  // ── Data ──
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [meters, setMeters] = useState<Meter[]>([]);
  const [readings, setReadings] = useState<MeterReading[]>([]);
  const [bills, setBills] = useState<Bill[]>([]);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [tariffs, setTariffs] = useState<Tariff[]>([]);
  const [sysUsers, setSysUsers] = useState<SystemUser[]>([]);
  const [myBills, setMyBills] = useState<Bill[]>([]);
  const [myPayments, setMyPayments] = useState<Payment[]>([]);

  // ── Modals ──
  const [custModal, setCustModal] = useState(false);
  const [editCust, setEditCust] = useState<Customer | null>(null);
  const [custForm, setCustForm] = useState<Customer>({ fullNames: "", nationalId: "", email: "", phoneNumber: "", address: "" });

  const [meterModal, setMeterModal] = useState(false);
  const [editMeter, setEditMeter] = useState<Meter | null>(null);
  const [meterForm, setMeterForm] = useState<Meter>({ meterNumber: "", meterType: "WATER", installationDate: "", customerId: 0 });

  const [readingModal, setReadingModal] = useState(false);
  const [readingForm, setReadingForm] = useState<MeterReading>({ meterId: 0, previousReading: 0, currentReading: 0, readingDate: TODAY });

  const [tariffModal, setTariffModal] = useState(false);
  const [tariffForm, setTariffForm] = useState<Tariff>({ name: "", meterType: "WATER", tariffType: "FLAT", ratePerUnit: 0, fixedCharge: 0, vatPercentage: 18, latePaymentPenalty: 0, effectiveFrom: "" });

  const [payModal, setPayModal] = useState<Bill | null>(null);
  const [payForm, setPayForm] = useState({ billReference: "", amountPaid: 0, paymentMethod: "CASH", paymentDate: TODAY });

  const [regModal, setRegModal] = useState(false);
  const [regForm, setRegForm] = useState({ fullNames: "", email: "", countryCode: "+250", phoneNumber: "", password: "", role: "ROLE_OPERATOR" });

  const [billDetail, setBillDetail] = useState<Bill | null>(null);
  const [billPayments, setBillPayments] = useState<Payment[]>([]);

  const [toast, setToast] = useState<{ msg: string; type: "success" | "error" | "info" } | null>(null);
  const showToast = (msg: string, type: "success" | "error" | "info" = "success") => {
    setToast({ msg, type });
    setTimeout(() => setToast(null), 4000);
  };

  // ── Auth check ────────────────────────────────────────────────────────────
  useEffect(() => {
    const saved = localStorage.getItem("ubs_user");
    if (!saved) { router.push("/login"); return; }
    const u: AuthUser = JSON.parse(saved);
    setUser(u);
    // default tab per role
    const defaultTab: Record<string, string> = {
      ROLE_ADMIN: "customers",
      ROLE_OPERATOR: "readings",
      ROLE_FINANCE: "bills",
      ROLE_CUSTOMER: "my-bills",
    };
    setTab(defaultTab[u.role] ?? "customers");
  }, [router]);

  const logout = () => { localStorage.removeItem("ubs_user"); router.push("/login"); };

  // ── API helper ────────────────────────────────────────────────────────────
  const api = useCallback(async (path: string, opts: RequestInit = {}) => {
    const saved = localStorage.getItem("ubs_user");
    if (!saved) return null;
    const token = JSON.parse(saved).token;
    try {
      const res = await fetch(`${API}${path}`, {
        ...opts,
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}`, ...(opts.headers ?? {}) },
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.message || `HTTP ${res.status}`);
      return data;
    } catch (e: unknown) {
      showToast(e instanceof Error ? e.message : "Network error", "error");
      return null;
    }
  }, []);

  // ── Fetch on tab change ───────────────────────────────────────────────────
  useEffect(() => {
    if (!user) return;
    const r = user.role;
    if (tab === "customers" && r !== "ROLE_CUSTOMER") fetchCustomers();
    if (tab === "meters"    && r !== "ROLE_CUSTOMER") fetchMeters();
    if (tab === "readings"  && r !== "ROLE_CUSTOMER") fetchReadings();
    if (tab === "bills"     && (r === "ROLE_ADMIN" || r === "ROLE_FINANCE")) fetchBills();
    if (tab === "payments"  && (r === "ROLE_ADMIN" || r === "ROLE_FINANCE")) fetchPayments();
    if (tab === "tariffs"   && (r === "ROLE_ADMIN" || r === "ROLE_FINANCE")) fetchTariffs();
    if (tab === "users"     && r === "ROLE_ADMIN") fetchSysUsers();
    if (tab === "my-bills"  && r === "ROLE_CUSTOMER") fetchMyBills();
    if (tab === "my-payments" && r === "ROLE_CUSTOMER") fetchMyPayments();
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab, user]);

  // ── Customers ─────────────────────────────────────────────────────────────
  const fetchCustomers = async () => {
    const d = await api("/api/customers");
    if (d?.success) setCustomers(d.data);
  };
  const saveCust = async (e: React.FormEvent) => {
    e.preventDefault();
    const isEdit = !!editCust?.id;
    const d = await api(isEdit ? `/api/customers/${editCust?.id}` : "/api/customers",
      { method: isEdit ? "PUT" : "POST", body: JSON.stringify(custForm) });
    if (d?.success) { showToast(`Customer ${isEdit ? "updated" : "registered"}`); setCustModal(false); fetchCustomers(); }
  };
  const openNewCust = () => {
    setEditCust(null);
    setCustForm({ fullNames: "", nationalId: "", email: "", phoneNumber: "", address: "" });
    setCustModal(true);
  };
  const openEditCust = (c: Customer) => {
    setEditCust(c);
    setCustForm({ fullNames: c.fullNames, nationalId: c.nationalId, email: c.email, phoneNumber: c.phoneNumber, address: c.address });
    setCustModal(true);
  };
  const toggleCustStatus = async (c: Customer) => {
    const next = c.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    const d = await api(`/api/customers/${c.id}/status?status=${next}`, { method: "PATCH" });
    if (d?.success) { showToast(`Customer ${next.toLowerCase()}`); fetchCustomers(); }
  };

  // ── Meters ────────────────────────────────────────────────────────────────
  const fetchMeters = async () => {
    const d = await api("/api/meters");
    if (d?.success) setMeters(d.data);
  };
  const saveMeter = async (e: React.FormEvent) => {
    e.preventDefault();
    const isEdit = !!editMeter?.id;
    const d = await api(isEdit ? `/api/meters/${editMeter?.id}` : "/api/meters",
      { method: isEdit ? "PUT" : "POST", body: JSON.stringify(meterForm) });
    if (d?.success) { showToast(`Meter ${isEdit ? "updated" : "registered"}`); setMeterModal(false); fetchMeters(); }
  };
  const openNewMeter = () => {
    // fetch customers if not loaded yet
    if (customers.length === 0) fetchCustomers();
    setEditMeter(null);
    setMeterForm({ meterNumber: "", meterType: "WATER", installationDate: "", customerId: 0 });
    setMeterModal(true);
  };
  const openEditMeter = (m: Meter) => {
    if (customers.length === 0) fetchCustomers();
    setEditMeter(m);
    setMeterForm({ meterNumber: m.meterNumber, meterType: m.meterType, installationDate: m.installationDate, customerId: m.customerId });
    setMeterModal(true);
  };
  const toggleMeterStatus = async (m: Meter) => {
    const next = m.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    const d = await api(`/api/meters/${m.id}/status?status=${next}`, { method: "PATCH" });
    if (d?.success) { showToast(`Meter ${next.toLowerCase()}`); fetchMeters(); }
  };

  // ── Meter Readings ────────────────────────────────────────────────────────
  const fetchReadings = async () => {
    const d = await api("/api/meter-readings");
    if (d?.success) setReadings(d.data);
  };
  const openNewReading = () => {
    if (meters.length === 0) fetchMeters();
    setReadingForm({ meterId: 0, previousReading: 0, currentReading: 0, readingDate: TODAY });
    setReadingModal(true);
  };
  const saveReading = async (e: React.FormEvent) => {
    e.preventDefault();
    if (readingForm.meterId === 0) { showToast("Please select a meter", "error"); return; }
    if (readingForm.currentReading <= readingForm.previousReading) {
      showToast("Current reading must be greater than previous reading", "error"); return;
    }
    const d = await api("/api/meter-readings", { method: "POST", body: JSON.stringify(readingForm) });
    if (d?.success) { showToast("Meter reading captured"); setReadingModal(false); fetchReadings(); }
  };

  // ── Bills ─────────────────────────────────────────────────────────────────
  const fetchBills = async () => {
    const d = await api("/api/bills");
    if (d?.success) setBills(d.data);
  };
  const generateBill = async (readingId: number) => {
    const d = await api(`/api/bills/generate/${readingId}`, { method: "POST" });
    if (d?.success) { showToast("Bill generated successfully"); fetchBills(); }
  };
  const approveBill = async (id: number) => {
    const d = await api(`/api/bills/${id}/approve`, { method: "PATCH" });
    if (d?.success) { showToast("Bill approved"); fetchBills(); }
  };
  const openBillDetail = async (b: Bill) => {
    setBillDetail(b);
    const d = await api(`/api/payments/bill/${b.id}`);
    if (d?.success) setBillPayments(d.data);
  };

  // ── My Bills (CUSTOMER) ───────────────────────────────────────────────────
  const fetchMyBills = async () => {
    if (!user) return;
    const d = await api(`/api/bills/customer/${user.userId}`);
    if (d?.success) setMyBills(d.data);
  };
  const fetchMyPayments = async () => {
    // customers fetch their bills, then we aggregate per-bill payments
    // simplest: just reload bills and pick PAID/PARTIALLY_PAID
    const d = await api(`/api/bills/customer/${user?.userId}`);
    if (d?.success) setMyPayments(
      (d.data as Bill[])
        .filter((b: Bill) => b.amountPaid > 0)
        .map((b: Bill) => ({
          id: b.id,
          billReference: b.billReference,
          amountPaid: b.amountPaid,
          paymentMethod: "—",
          paymentDate: "—",
          remainingBalance: b.outstandingBalance,
          billStatus: b.status,
          createdAt: b.createdAt,
        }))
    );
  };

  // ── Payments ──────────────────────────────────────────────────────────────
  const fetchPayments = async () => {
    const d = await api("/api/payments");
    if (d?.success) setPayments(d.data);
  };
  const openPayModal = (b: Bill) => {
    setPayForm({ billReference: b.billReference, amountPaid: b.outstandingBalance, paymentMethod: "CASH", paymentDate: TODAY });
    setPayModal(b);
  };
  const savePayment = async (e: React.FormEvent) => {
    e.preventDefault();
    const d = await api("/api/payments", { method: "POST", body: JSON.stringify(payForm) });
    if (d?.success) {
      showToast("Payment recorded");
      setPayModal(null);
      fetchBills();
      fetchPayments();
    }
  };

  // ── Tariffs ───────────────────────────────────────────────────────────────
  const fetchTariffs = async () => {
    const d = await api("/api/tariffs");
    if (d?.success) setTariffs(d.data);
  };
  const saveTariff = async (e: React.FormEvent) => {
    e.preventDefault();
    const d = await api("/api/tariffs", { method: "POST", body: JSON.stringify(tariffForm) });
    if (d?.success) { showToast("Tariff created"); setTariffModal(false); fetchTariffs(); }
  };
  const deactivateTariff = async (id: number) => {
    if (!confirm("Deactivate this tariff? This cannot be undone.")) return;
    const d = await api(`/api/tariffs/${id}/deactivate`, { method: "PATCH" });
    if (d?.success) { showToast("Tariff deactivated"); fetchTariffs(); }
  };

  // ── System Users ──────────────────────────────────────────────────────────
  const fetchSysUsers = async () => {
    const d = await api("/api/users");
    if (d?.success) setSysUsers(d.data);
  };
  const registerUser = async (e: React.FormEvent) => {
    e.preventDefault();
    const d = await api("/api/auth/register", { method: "POST", body: JSON.stringify(regForm) });
    if (d?.success) { showToast("User registered"); setRegModal(false); fetchSysUsers(); }
  };
  const toggleUserStatus = async (u: SystemUser) => {
    const next = u.status === "ACTIVE" ? "DISABLED" : "ACTIVE";
    const d = await api(`/api/users/${u.id}/status?status=${next}`, { method: "PATCH" });
    if (d?.success) { showToast(`User ${next.toLowerCase()}`); fetchSysUsers(); }
  };
  const deleteUser = async (id: number) => {
    if (!confirm("Permanently delete this user?")) return;
    const d = await api(`/api/users/${id}`, { method: "DELETE" });
    if (d?.success) { showToast("User deleted"); fetchSysUsers(); }
  };

  if (!user) return null;

  const isAdmin    = user.role === "ROLE_ADMIN";
  const isOperator = user.role === "ROLE_OPERATOR";
  const isFinance  = user.role === "ROLE_FINANCE";
  const isCustomer = user.role === "ROLE_CUSTOMER";

  const canSeeCustomers  = isAdmin || isOperator || isFinance;
  const canSeeMeters     = isAdmin || isOperator || isFinance;
  const canSeeReadings   = isAdmin || isOperator || isFinance;
  const canSeeBills      = isAdmin || isFinance;
  const canSeePayments   = isAdmin || isFinance;
  const canSeeTariffs    = isAdmin || isFinance;

  const roleColor: Record<string, string> = {
    ROLE_ADMIN:    "rgba(239,68,68,0.15)",
    ROLE_OPERATOR: "rgba(245,158,11,0.15)",
    ROLE_FINANCE:  "rgba(16,185,129,0.15)",
    ROLE_CUSTOMER: "rgba(79,70,229,0.15)",
  };
  const roleText: Record<string, string> = {
    ROLE_ADMIN:    "var(--danger)",
    ROLE_OPERATOR: "var(--warning)",
    ROLE_FINANCE:  "var(--success)",
    ROLE_CUSTOMER: "var(--primary)",
  };

  // ── render ─────────────────────────────────────────────────────────────────
  return (
    <>
      {/* ── HEADER ──────────────────────────────────────────────────────── */}
      <header>
        <div className="app-title">
          <span>⚡</span> WASAC / REG — Utility Billing
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: "1.25rem" }}>
          <span style={{ fontSize: "0.88rem", color: "var(--text-muted)" }}>
            {user.fullNames}
          </span>
          <span className="badge" style={{
            background: roleColor[user.role] ?? "rgba(255,255,255,0.08)",
            color: roleText[user.role] ?? "var(--foreground)",
            border: `1px solid ${roleText[user.role] ?? "#fff"}33`,
          }}>
            {user.role.replace("ROLE_", "")}
          </span>
          <button className="btn btn-secondary" style={{ padding: "0.45rem 1rem", fontSize: "0.88rem" }} onClick={logout}>
            Logout
          </button>
        </div>
      </header>

      <main>
        {toast && (
          <div className={`toast toast-${toast.type}`}>
            <span>{toast.type === "success" ? "✅" : toast.type === "error" ? "❌" : "ℹ️"}</span>
            {toast.msg}
          </div>
        )}

        <div className="dashboard-grid">
          {/* ── SIDEBAR ──────────────────────────────────────────────── */}
          <aside className="glass sidebar">
            <div style={{ fontSize: "0.72rem", color: "var(--text-muted)", padding: "0 0.5rem 0.75rem", textTransform: "uppercase", fontWeight: 700, letterSpacing: "0.09em" }}>
              Menu
            </div>

            {/* ADMIN & shared views */}
            {canSeeCustomers && <SBtn label="👥 Customers"     active={tab === "customers"}  onClick={() => setTab("customers")} />}
            {canSeeMeters    && <SBtn label="🔌 Meters"        active={tab === "meters"}     onClick={() => setTab("meters")} />}
            {canSeeReadings  && <SBtn label="📊 Meter Readings" active={tab === "readings"}  onClick={() => setTab("readings")} />}
            {canSeeBills     && <SBtn label="🧾 Bills"         active={tab === "bills"}      onClick={() => setTab("bills")} />}
            {canSeePayments  && <SBtn label="💳 Payments"      active={tab === "payments"}   onClick={() => setTab("payments")} />}
            {canSeeTariffs   && <SBtn label="📋 Tariffs"       active={tab === "tariffs"}    onClick={() => setTab("tariffs")} />}
            {isAdmin         && <SBtn label="🛡️ System Users"  active={tab === "users"}      onClick={() => setTab("users")} />}

            {/* CUSTOMER self-service */}
            {isCustomer && <SBtn label="🧾 My Bills"     active={tab === "my-bills"}    onClick={() => setTab("my-bills")} />}
            {isCustomer && <SBtn label="💳 My Payments"  active={tab === "my-payments"} onClick={() => setTab("my-payments")} />}
          </aside>

          {/* ── MAIN CONTENT ─────────────────────────────────────────── */}
          <div className="content-area">

            {/* ════ CUSTOMERS ════ */}
            {tab === "customers" && canSeeCustomers && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>Customers</h2>
                    <p style={sub}>Registered utility service customers</p>
                  </div>
                  {/* ADMIN & OPERATOR can register customers */}
                  {(isAdmin || isOperator) && (
                    <button className="btn btn-primary" onClick={openNewCust}>+ Register Customer</button>
                  )}
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>ID</th><th>Full Names</th><th>National ID</th><th>Email</th><th>Phone</th><th>Address</th><th>Status</th>
                      {(isAdmin || isOperator) && <th>Actions</th>}
                    </tr></thead>
                    <tbody>
                      {customers.length === 0 && <EmptyRow cols={isAdmin || isOperator ? 8 : 7} />}
                      {customers.map(c => (
                        <tr key={c.id}>
                          <td style={{ fontWeight: 600 }}>{c.id}</td>
                          <td>{c.fullNames}</td>
                          <td style={mono}>{c.nationalId}</td>
                          <td>{c.email}</td>
                          <td>{c.phoneNumber}</td>
                          <td>{c.address}</td>
                          <td><StatusBadge s={c.status ?? ""} /></td>
                          {(isAdmin || isOperator) && (
                            <td>
                              <div style={btnRow}>
                                {/* ADMIN & OPERATOR can edit */}
                                <button className="btn btn-secondary" style={sm} onClick={() => openEditCust(c)}>Edit</button>
                                {/* Only ADMIN can change status */}
                                {isAdmin && (
                                  <button className={`btn ${c.status === "ACTIVE" ? "btn-danger" : "btn-success"}`} style={sm}
                                    onClick={() => toggleCustStatus(c)}>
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

            {/* ════ METERS ════ */}
            {tab === "meters" && canSeeMeters && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>Meters</h2>
                    <p style={sub}>Water and electricity meters per customer</p>
                  </div>
                  {/* ADMIN & OPERATOR can register meters */}
                  {(isAdmin || isOperator) && (
                    <button className="btn btn-primary" onClick={openNewMeter}>+ Register Meter</button>
                  )}
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>ID</th><th>Meter Number</th><th>Type</th><th>Customer</th><th>Installed</th><th>Status</th>
                      {(isAdmin || isOperator) && <th>Actions</th>}
                    </tr></thead>
                    <tbody>
                      {meters.length === 0 && <EmptyRow cols={isAdmin || isOperator ? 7 : 6} />}
                      {meters.map(m => (
                        <tr key={m.id}>
                          <td style={{ fontWeight: 600 }}>{m.id}</td>
                          <td style={mono}>{m.meterNumber}</td>
                          <td><MeterTypeBadge t={m.meterType} /></td>
                          <td>{m.customerName}</td>
                          <td>{m.installationDate}</td>
                          <td><StatusBadge s={m.status ?? ""} /></td>
                          {(isAdmin || isOperator) && (
                            <td>
                              <div style={btnRow}>
                                <button className="btn btn-secondary" style={sm} onClick={() => openEditMeter(m)}>Edit</button>
                                {/* Only ADMIN can change meter status */}
                                {isAdmin && (
                                  <button className={`btn ${m.status === "ACTIVE" ? "btn-danger" : "btn-success"}`} style={sm}
                                    onClick={() => toggleMeterStatus(m)}>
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

            {/* ════ METER READINGS ════ */}
            {tab === "readings" && canSeeReadings && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>Meter Readings</h2>
                    <p style={sub}>
                      {isOperator
                        ? "Capture monthly readings for active meters"
                        : "Monthly consumption readings — generate bills from here"}
                    </p>
                  </div>
                  <div style={btnRow}>
                    {/* ADMIN & OPERATOR can capture readings */}
                    {(isAdmin || isOperator) && (
                      <button className="btn btn-primary" onClick={openNewReading}>+ Capture Reading</button>
                    )}
                    {/* ADMIN & FINANCE can jump to bills */}
                    {(isAdmin || isFinance) && (
                      <button className="btn btn-secondary" onClick={() => setTab("bills")}>🧾 Go to Bills</button>
                    )}
                  </div>
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>ID</th><th>Meter</th><th>Prev</th><th>Current</th><th>Consumption</th><th>Date</th><th>Period</th>
                      {(isAdmin || isFinance) && <th>Generate Bill</th>}
                    </tr></thead>
                    <tbody>
                      {readings.length === 0 && <EmptyRow cols={(isAdmin || isFinance) ? 8 : 7} />}
                      {readings.map(r => (
                        <tr key={r.id}>
                          <td style={{ fontWeight: 600 }}>{r.id}</td>
                          <td style={mono}>{r.meterNumber}</td>
                          <td>{fmt(r.previousReading)} u</td>
                          <td>{fmt(r.currentReading)} u</td>
                          <td style={{ color: "var(--accent)", fontWeight: 600 }}>{fmt(r.consumption)} u</td>
                          <td>{r.readingDate}</td>
                          <td>{r.readingMonth != null ? `${MONTHS[r.readingMonth - 1]} ${r.readingYear}` : "—"}</td>
                          {(isAdmin || isFinance) && (
                            <td>
                              <button className="btn btn-primary" style={sm} onClick={() => generateBill(r.id!)}>
                                Generate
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

            {/* ════ BILLS ════ */}
            {tab === "bills" && canSeeBills && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>Bills</h2>
                    <p style={sub}>All utility bills — approve and manage payments</p>
                  </div>
                  <button className="btn btn-secondary" style={{ fontSize: "0.85rem" }} onClick={fetchBills}>↻ Refresh</button>
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>Reference</th><th>Customer</th><th>Meter</th><th>Period</th><th>Total</th><th>Paid</th><th>Balance</th><th>Status</th><th>Approved</th><th>Actions</th>
                    </tr></thead>
                    <tbody>
                      {bills.length === 0 && <EmptyRow cols={10} text="No bills yet — generate from Meter Readings tab" />}
                      {bills.map(b => (
                        <tr key={b.id}>
                          <td style={{ ...mono, fontSize: "0.78rem" }}>{b.billReference}</td>
                          <td>{b.customerName}</td>
                          <td style={{ ...mono, fontSize: "0.82rem" }}>{b.meterNumber}</td>
                          <td>{MONTHS[(b.billingMonth ?? 1) - 1]} {b.billingYear}</td>
                          <td style={{ fontWeight: 600 }}>{fmt(b.totalAmount)} RWF</td>
                          <td style={{ color: "var(--success)" }}>{fmt(b.amountPaid)} RWF</td>
                          <td style={{ color: b.outstandingBalance > 0 ? "var(--danger)" : "var(--success)", fontWeight: 600 }}>
                            {fmt(b.outstandingBalance)} RWF
                          </td>
                          <td><span className={`badge ${billBadge(b.status)}`}>{b.status.replace("_", " ")}</span></td>
                          <td>
                            <span className={`badge ${b.approved ? "badge-active" : "badge-inactive"}`}>
                              {b.approved ? "Yes" : "Pending"}
                            </span>
                          </td>
                          <td>
                            <div style={{ display: "flex", gap: "0.35rem", flexWrap: "wrap" }}>
                              <button className="btn btn-secondary" style={sm} onClick={() => openBillDetail(b)}>Detail</button>
                              {/* ADMIN & FINANCE can approve unapproved bills */}
                              {!b.approved && (isAdmin || isFinance) && (
                                <button className="btn btn-success" style={sm} onClick={() => approveBill(b.id)}>Approve</button>
                              )}
                              {/* ADMIN & FINANCE can record payment on approved, unpaid bills */}
                              {b.approved && b.status !== "PAID" && (isAdmin || isFinance) && (
                                <button className="btn btn-primary" style={sm} onClick={() => openPayModal(b)}>Pay</button>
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

            {/* ════ PAYMENTS ════ */}
            {tab === "payments" && canSeePayments && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>Payment Records</h2>
                    <p style={sub}>All recorded payment transactions</p>
                  </div>
                  <button className="btn btn-secondary" style={{ fontSize: "0.85rem" }} onClick={fetchPayments}>↻ Refresh</button>
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>ID</th><th>Bill Reference</th><th>Amount Paid</th><th>Method</th><th>Payment Date</th><th>Balance After</th><th>Bill Status</th>
                    </tr></thead>
                    <tbody>
                      {payments.length === 0 && <EmptyRow cols={7} />}
                      {payments.map(p => (
                        <tr key={p.id}>
                          <td style={{ fontWeight: 600 }}>{p.id}</td>
                          <td style={mono}>{p.billReference}</td>
                          <td style={{ color: "var(--success)", fontWeight: 600 }}>{fmt(p.amountPaid)} RWF</td>
                          <td><span className="badge badge-active">{p.paymentMethod}</span></td>
                          <td>{p.paymentDate?.toString()}</td>
                          <td style={{ color: (p.remainingBalance ?? 0) > 0 ? "var(--warning)" : "var(--success)" }}>
                            {fmt(p.remainingBalance)} RWF
                          </td>
                          <td><span className={`badge ${billBadge(p.billStatus)}`}>{p.billStatus?.replace("_"," ")}</span></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════ TARIFFS ════ */}
            {tab === "tariffs" && canSeeTariffs && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>Tariff Configurations</h2>
                    <p style={sub}>Rate schedules per meter type — versioned, future-dated</p>
                  </div>
                  {/* Only ADMIN can create tariffs */}
                  {isAdmin && (
                    <button className="btn btn-primary" onClick={() => {
                      setTariffForm({ name: "", meterType: "WATER", tariffType: "FLAT", ratePerUnit: 0, fixedCharge: 0, vatPercentage: 18, latePaymentPenalty: 0, effectiveFrom: "" });
                      setTariffModal(true);
                    }}>+ Create Tariff</button>
                  )}
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>Name</th><th>Meter Type</th><th>Tariff Type</th><th>Rate/Unit</th><th>Fixed</th><th>VAT%</th><th>Penalty</th><th>Effective From</th><th>Active</th>
                      {isAdmin && <th>Actions</th>}
                    </tr></thead>
                    <tbody>
                      {tariffs.length === 0 && <EmptyRow cols={isAdmin ? 10 : 9} />}
                      {tariffs.map(t => (
                        <tr key={t.id}>
                          <td style={{ fontWeight: 600 }}>{t.name}</td>
                          <td><MeterTypeBadge t={t.meterType} /></td>
                          <td>{t.tariffType}</td>
                          <td>{fmt(t.ratePerUnit)} RWF</td>
                          <td>{fmt(t.fixedCharge)} RWF</td>
                          <td>{t.vatPercentage}%</td>
                          <td>{fmt(t.latePaymentPenalty)} RWF</td>
                          <td>{t.effectiveFrom}</td>
                          <td><span className={`badge ${t.active ? "badge-active" : "badge-inactive"}`}>{t.active ? "Active" : "Inactive"}</span></td>
                          {isAdmin && (
                            <td>
                              {t.active && (
                                <button className="btn btn-danger" style={sm} onClick={() => deactivateTariff(t.id!)}>Deactivate</button>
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

            {/* ════ SYSTEM USERS (ADMIN only) ════ */}
            {tab === "users" && isAdmin && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>System Users</h2>
                    <p style={sub}>Staff accounts and access roles — Admin, Operator, Finance</p>
                  </div>
                  <button className="btn btn-primary" onClick={() => {
                    setRegForm({ fullNames: "", email: "", countryCode: "+250", phoneNumber: "", password: "", role: "ROLE_OPERATOR" });
                    setRegModal(true);
                  }}>+ Register User</button>
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>ID</th><th>Full Names</th><th>Email</th><th>Phone</th><th>Role</th><th>Status</th><th>Actions</th>
                    </tr></thead>
                    <tbody>
                      {sysUsers.length === 0 && <EmptyRow cols={7} />}
                      {sysUsers.map(u => (
                        <tr key={u.id}>
                          <td style={{ fontWeight: 600 }}>{u.id}</td>
                          <td>{u.fullNames}</td>
                          <td>{u.email}</td>
                          <td>{u.phoneNumber}</td>
                          <td>
                            <span className="badge" style={{
                              background: roleColor[u.role] ?? "rgba(255,255,255,0.08)",
                              color: roleText[u.role] ?? "var(--foreground)",
                              border: `1px solid ${roleText[u.role] ?? "#fff"}44`,
                            }}>
                              {u.role?.replace("ROLE_", "")}
                            </span>
                          </td>
                          <td><StatusBadge s={u.status} active="ACTIVE" inactive="DISABLED" /></td>
                          <td>
                            <div style={btnRow}>
                              <button className={`btn ${u.status === "ACTIVE" ? "btn-danger" : "btn-success"}`} style={sm}
                                onClick={() => toggleUserStatus(u)}>
                                {u.status === "ACTIVE" ? "Disable" : "Enable"}
                              </button>
                              <button className="btn btn-danger" style={sm} onClick={() => deleteUser(u.id)}>Delete</button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════ MY BILLS (CUSTOMER) ════ */}
            {tab === "my-bills" && isCustomer && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>My Bills</h2>
                    <p style={sub}>Your utility bills — water and electricity</p>
                  </div>
                  <button className="btn btn-secondary" style={{ fontSize: "0.85rem" }} onClick={fetchMyBills}>↻ Refresh</button>
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>Reference</th><th>Meter</th><th>Period</th><th>Total Amount</th><th>Amount Paid</th><th>Outstanding</th><th>Due Date</th><th>Status</th><th>Detail</th>
                    </tr></thead>
                    <tbody>
                      {myBills.length === 0 && <EmptyRow cols={9} text="No bills found for your account" />}
                      {myBills.map(b => (
                        <tr key={b.id}>
                          <td style={{ ...mono, fontSize: "0.78rem" }}>{b.billReference}</td>
                          <td style={mono}>{b.meterNumber}</td>
                          <td>{MONTHS[(b.billingMonth ?? 1) - 1]} {b.billingYear}</td>
                          <td style={{ fontWeight: 600 }}>{fmt(b.totalAmount)} RWF</td>
                          <td style={{ color: "var(--success)" }}>{fmt(b.amountPaid)} RWF</td>
                          <td style={{ color: b.outstandingBalance > 0 ? "var(--danger)" : "var(--success)", fontWeight: 600 }}>
                            {fmt(b.outstandingBalance)} RWF
                          </td>
                          <td style={{ color: b.outstandingBalance > 0 ? "var(--warning)" : "var(--text-muted)" }}>{b.dueDate}</td>
                          <td><span className={`badge ${billBadge(b.status)}`}>{b.status.replace("_"," ")}</span></td>
                          <td>
                            <button className="btn btn-secondary" style={sm} onClick={() => openBillDetail(b)}>View</button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* ════ MY PAYMENTS (CUSTOMER) ════ */}
            {tab === "my-payments" && isCustomer && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={rowBetween}>
                  <div>
                    <h2>My Payment History</h2>
                    <p style={sub}>Bills where you have made at least one payment</p>
                  </div>
                  <button className="btn btn-secondary" style={{ fontSize: "0.85rem" }} onClick={fetchMyPayments}>↻ Refresh</button>
                </div>
                <div className="table-container">
                  <table>
                    <thead><tr>
                      <th>Bill Reference</th><th>Amount Paid</th><th>Remaining Balance</th><th>Bill Status</th>
                    </tr></thead>
                    <tbody>
                      {myPayments.length === 0 && <EmptyRow cols={4} text="No payments recorded yet" />}
                      {myPayments.map(p => (
                        <tr key={p.id}>
                          <td style={mono}>{p.billReference}</td>
                          <td style={{ color: "var(--success)", fontWeight: 600 }}>{fmt(p.amountPaid)} RWF</td>
                          <td style={{ color: (p.remainingBalance ?? 0) > 0 ? "var(--warning)" : "var(--success)" }}>
                            {fmt(p.remainingBalance)} RWF
                          </td>
                          <td><span className={`badge ${billBadge(p.billStatus)}`}>{p.billStatus?.replace("_"," ")}</span></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

          </div>{/* end content-area */}
        </div>
      </main>

      {/* ══════════════ MODALS ══════════════════════════════════════════════ */}

      {/* CUSTOMER FORM */}
      {custModal && (
        <Modal title={editCust ? "Edit Customer" : "Register Customer"} onClose={() => setCustModal(false)}>
          <form onSubmit={saveCust}>
            <Grid2>
              <FG label="Full Names" style={{ gridColumn: "1 / -1" }}>
                <input type="text" required value={custForm.fullNames} onChange={e => setCustForm({ ...custForm, fullNames: e.target.value })} />
              </FG>
              <FG label="National ID">
                <input type="text" required value={custForm.nationalId} onChange={e => setCustForm({ ...custForm, nationalId: e.target.value })} />
              </FG>
              <FG label="Email">
                <input type="email" required value={custForm.email} onChange={e => setCustForm({ ...custForm, email: e.target.value })} />
              </FG>
              <FG label="Phone Number">
                <input type="text" required value={custForm.phoneNumber} onChange={e => setCustForm({ ...custForm, phoneNumber: e.target.value })} placeholder="+250 7xxxxxxxx" />
              </FG>
              <FG label="Address">
                <input type="text" required value={custForm.address} onChange={e => setCustForm({ ...custForm, address: e.target.value })} />
              </FG>
            </Grid2>
            <ModalActions onCancel={() => setCustModal(false)} label="Save Customer" />
          </form>
        </Modal>
      )}

      {/* METER FORM */}
      {meterModal && (
        <Modal title={editMeter ? "Edit Meter" : "Register Meter"} onClose={() => setMeterModal(false)}>
          <form onSubmit={saveMeter}>
            <Grid2>
              <FG label="Meter Number">
                <input type="text" required value={meterForm.meterNumber} onChange={e => setMeterForm({ ...meterForm, meterNumber: e.target.value })} />
              </FG>
              <FG label="Meter Type">
                <select value={meterForm.meterType} onChange={e => setMeterForm({ ...meterForm, meterType: e.target.value as "WATER" | "ELECTRICITY" })}>
                  <option value="WATER">💧 Water</option>
                  <option value="ELECTRICITY">⚡ Electricity</option>
                </select>
              </FG>
              <FG label="Installation Date">
                <input type="date" required value={meterForm.installationDate} onChange={e => setMeterForm({ ...meterForm, installationDate: e.target.value })} />
              </FG>
              <FG label="Customer">
                <select value={meterForm.customerId} onChange={e => setMeterForm({ ...meterForm, customerId: parseInt(e.target.value) })}>
                  <option value={0}>— select customer —</option>
                  {customers.map(c => <option key={c.id} value={c.id}>{c.fullNames} ({c.nationalId})</option>)}
                </select>
              </FG>
            </Grid2>
            <ModalActions onCancel={() => setMeterModal(false)} label="Save Meter" />
          </form>
        </Modal>
      )}

      {/* METER READING FORM */}
      {readingModal && (
        <Modal title="Capture Meter Reading" onClose={() => setReadingModal(false)}>
          <form onSubmit={saveReading}>
            <FG label="Meter" style={{ marginBottom: "1rem" }}>
              <select value={readingForm.meterId} onChange={e => setReadingForm({ ...readingForm, meterId: parseInt(e.target.value) })}>
                <option value={0}>— select active meter —</option>
                {meters.filter(m => m.status === "ACTIVE").map(m => (
                  <option key={m.id} value={m.id}>{m.meterNumber} — {m.customerName} ({m.meterType})</option>
                ))}
              </select>
            </FG>
            <Grid2>
              <FG label="Previous Reading (units)">
                <input type="number" step="0.01" required min="0" value={readingForm.previousReading}
                  onChange={e => setReadingForm({ ...readingForm, previousReading: parseFloat(e.target.value) })} />
              </FG>
              <FG label="Current Reading (units)">
                <input type="number" step="0.01" required min="0" value={readingForm.currentReading}
                  onChange={e => setReadingForm({ ...readingForm, currentReading: parseFloat(e.target.value) })} />
              </FG>
              <FG label="Reading Date" style={{ gridColumn: "1 / -1" }}>
                <input type="date" required value={readingForm.readingDate}
                  onChange={e => setReadingForm({ ...readingForm, readingDate: e.target.value })} />
              </FG>
            </Grid2>
            {readingForm.currentReading > 0 && readingForm.previousReading > 0 && (
              <div style={{ background: "rgba(6,182,212,0.08)", border: "1px solid rgba(6,182,212,0.25)", borderRadius: "8px", padding: "0.75rem 1rem", marginBottom: "1rem", fontSize: "0.9rem" }}>
                Consumption: <strong style={{ color: "var(--accent)" }}>
                  {(readingForm.currentReading - readingForm.previousReading).toFixed(2)} units
                </strong>
                {readingForm.currentReading <= readingForm.previousReading && (
                  <span style={{ color: "var(--danger)", marginLeft: "1rem" }}>⚠ Current must be greater than previous</span>
                )}
              </div>
            )}
            <ModalActions onCancel={() => setReadingModal(false)} label="Save Reading" />
          </form>
        </Modal>
      )}

      {/* PAYMENT FORM */}
      {payModal && (
        <Modal title="Record Payment" onClose={() => setPayModal(null)} maxWidth="480px">
          <div style={{ background: "rgba(255,255,255,0.03)", borderRadius: "8px", padding: "0.85rem 1rem", marginBottom: "1.25rem", fontSize: "0.9rem" }}>
            <div style={{ display: "flex", justifyContent: "space-between", marginBottom: "0.35rem" }}>
              <span style={{ color: "var(--text-muted)" }}>Bill Reference</span>
              <span style={mono}>{payModal.billReference}</span>
            </div>
            <div style={{ display: "flex", justifyContent: "space-between", marginBottom: "0.35rem" }}>
              <span style={{ color: "var(--text-muted)" }}>Customer</span>
              <span>{payModal.customerName}</span>
            </div>
            <div style={{ display: "flex", justifyContent: "space-between" }}>
              <span style={{ color: "var(--text-muted)" }}>Outstanding Balance</span>
              <span style={{ color: "var(--danger)", fontWeight: 700 }}>{fmt(payModal.outstandingBalance)} RWF</span>
            </div>
          </div>
          <form onSubmit={savePayment}>
            <FG label="Amount to Pay (RWF)" style={{ marginBottom: "1rem" }}>
              <input type="number" step="0.01" required min="1" max={payModal.outstandingBalance}
                value={payForm.amountPaid}
                onChange={e => setPayForm({ ...payForm, amountPaid: parseFloat(e.target.value) })} />
            </FG>
            <FG label="Payment Method" style={{ marginBottom: "1rem" }}>
              <select value={payForm.paymentMethod} onChange={e => setPayForm({ ...payForm, paymentMethod: e.target.value })}>
                <option value="CASH">Cash</option>
                <option value="BANK_TRANSFER">Bank Transfer</option>
                <option value="MOBILE_MONEY">Mobile Money</option>
                <option value="CHEQUE">Cheque</option>
              </select>
            </FG>
            <FG label="Payment Date" style={{ marginBottom: "1.5rem" }}>
              <input type="date" required value={payForm.paymentDate}
                onChange={e => setPayForm({ ...payForm, paymentDate: e.target.value })} />
            </FG>
            <ModalActions onCancel={() => setPayModal(null)} label="Record Payment" />
          </form>
        </Modal>
      )}

      {/* TARIFF FORM */}
      {tariffModal && (
        <Modal title="Create New Tariff" onClose={() => setTariffModal(false)}>
          <p style={{ ...sub, marginBottom: "1.25rem" }}>
            Effective date must be in the future. Tariffs apply to future billing cycles only.
          </p>
          <form onSubmit={saveTariff}>
            <Grid2>
              <FG label="Tariff Name" style={{ gridColumn: "1 / -1" }}>
                <input type="text" required value={tariffForm.name} onChange={e => setTariffForm({ ...tariffForm, name: e.target.value })} />
              </FG>
              <FG label="Meter Type">
                <select value={tariffForm.meterType} onChange={e => setTariffForm({ ...tariffForm, meterType: e.target.value as "WATER" | "ELECTRICITY" })}>
                  <option value="WATER">💧 Water</option>
                  <option value="ELECTRICITY">⚡ Electricity</option>
                </select>
              </FG>
              <FG label="Tariff Type">
                <select value={tariffForm.tariffType} onChange={e => setTariffForm({ ...tariffForm, tariffType: e.target.value as "FLAT" | "TIER_BASED" })}>
                  <option value="FLAT">Flat Rate</option>
                  <option value="TIER_BASED">Tier Based</option>
                </select>
              </FG>
              <FG label="Rate per Unit (RWF)">
                <input type="number" step="0.01" required min="0" value={tariffForm.ratePerUnit}
                  onChange={e => setTariffForm({ ...tariffForm, ratePerUnit: parseFloat(e.target.value) })} />
              </FG>
              <FG label="Fixed Service Charge (RWF)">
                <input type="number" step="0.01" required min="0" value={tariffForm.fixedCharge}
                  onChange={e => setTariffForm({ ...tariffForm, fixedCharge: parseFloat(e.target.value) })} />
              </FG>
              <FG label="VAT Percentage (%)">
                <input type="number" step="0.01" required min="0" value={tariffForm.vatPercentage}
                  onChange={e => setTariffForm({ ...tariffForm, vatPercentage: parseFloat(e.target.value) })} />
              </FG>
              <FG label="Late Payment Penalty (RWF)">
                <input type="number" step="0.01" required min="0" value={tariffForm.latePaymentPenalty}
                  onChange={e => setTariffForm({ ...tariffForm, latePaymentPenalty: parseFloat(e.target.value) })} />
              </FG>
              <FG label="Effective From (future date)" style={{ gridColumn: "1 / -1" }}>
                <input type="date" required min={TODAY} value={tariffForm.effectiveFrom}
                  onChange={e => setTariffForm({ ...tariffForm, effectiveFrom: e.target.value })} />
              </FG>
            </Grid2>
            <ModalActions onCancel={() => setTariffModal(false)} label="Create Tariff" />
          </form>
        </Modal>
      )}

      {/* REGISTER USER */}
      {regModal && (
        <Modal title="Register System User" onClose={() => setRegModal(false)}>
          <form onSubmit={registerUser}>
            <Grid2>
              <FG label="Full Names" style={{ gridColumn: "1 / -1" }}>
                <input type="text" required value={regForm.fullNames} onChange={e => setRegForm({ ...regForm, fullNames: e.target.value })} />
              </FG>
              <FG label="Email">
                <input type="email" required value={regForm.email} onChange={e => setRegForm({ ...regForm, email: e.target.value })} />
              </FG>
              <FG label="Phone Number">
                <div style={{ display: "flex", gap: "0.5rem" }}>
                  <input style={{ width: "80px" }} type="text" value={regForm.countryCode}
                    onChange={e => setRegForm({ ...regForm, countryCode: e.target.value })} />
                  <input type="text" required value={regForm.phoneNumber} placeholder="7xxxxxxxx"
                    onChange={e => setRegForm({ ...regForm, phoneNumber: e.target.value })} />
                </div>
              </FG>
              <FG label="Password (min 8 chars, must include symbol)">
                <input type="password" required minLength={8} value={regForm.password}
                  onChange={e => setRegForm({ ...regForm, password: e.target.value })} />
              </FG>
              <FG label="Role">
                <select value={regForm.role} onChange={e => setRegForm({ ...regForm, role: e.target.value })}>
                  <option value="ROLE_ADMIN">Admin</option>
                  <option value="ROLE_OPERATOR">Operator</option>
                  <option value="ROLE_FINANCE">Finance</option>
                </select>
              </FG>
            </Grid2>
            <ModalActions onCancel={() => setRegModal(false)} label="Register User" />
          </form>
        </Modal>
      )}

      {/* BILL DETAIL */}
      {billDetail && (
        <div className="modal-overlay">
          <div className="modal-content" style={{ maxWidth: "600px", background: "#f3f4f6" }}>
            <div style={{ display: "flex", justifyContent: "space-between", marginBottom: "1rem" }}>
              <span style={{ color: "#374151", fontWeight: 700, fontSize: "1.05rem" }}>Bill Detail</span>
              <div style={btnRow}>
                <button className="btn btn-primary" style={{ padding: "0.4rem 0.9rem", fontSize: "0.85rem" }} onClick={() => window.print()}>🖨️ Print</button>
                <button style={{ ...sm, background: "rgba(0,0,0,0.08)", color: "#374151", border: "none", borderRadius: "8px", cursor: "pointer" }} onClick={() => { setBillDetail(null); setBillPayments([]); }}>✕ Close</button>
              </div>
            </div>
            <div className="payslip-container">
              <div className="payslip-header">
                <h2>WASAC / REG UTILITY BILLING SYSTEM</h2>
                <h3>BILL — {MONTHS[(billDetail.billingMonth ?? 1) - 1].toUpperCase()} {billDetail.billingYear}</h3>
              </div>
              <div className="payslip-meta">
                <div>
                  <p><strong>Reference:</strong> {billDetail.billReference}</p>
                  <p><strong>Customer:</strong> {billDetail.customerName}</p>
                  <p><strong>Meter:</strong> {billDetail.meterNumber}</p>
                </div>
                <div style={{ textAlign: "right" }}>
                  <p><strong>Status:</strong> {billDetail.status.replace("_"," ")}</p>
                  <p><strong>Approved:</strong> {billDetail.approved ? "Yes" : "Pending"}</p>
                  <p><strong>Due Date:</strong> {billDetail.dueDate}</p>
                </div>
              </div>

              <div className="payslip-section-title">CHARGES</div>
              <div className="payslip-row"><span>Consumption ({fmt(billDetail.consumption)} units):</span><span>{fmt(billDetail.consumptionCharges)} RWF</span></div>
              <div className="payslip-row"><span>Fixed Service Charge:</span><span>{fmt(billDetail.fixedCharge)} RWF</span></div>
              <div className="payslip-row"><span>VAT:</span><span>{fmt(billDetail.vatAmount)} RWF</span></div>
              <div className="payslip-row payslip-total"><span>TOTAL AMOUNT:</span><span>{fmt(billDetail.totalAmount)} RWF</span></div>

              <div className="payslip-section-title">PAYMENT SUMMARY</div>
              <div className="payslip-row"><span>Amount Paid:</span><span style={{ color: "#059669" }}>{fmt(billDetail.amountPaid)} RWF</span></div>
              <div className="payslip-row payslip-total" style={{ borderTop: "2px solid #111827", marginTop: "0.5rem" }}>
                <span>OUTSTANDING BALANCE:</span>
                <span style={{ color: billDetail.outstandingBalance > 0 ? "#dc2626" : "#059669" }}>
                  {fmt(billDetail.outstandingBalance)} RWF
                </span>
              </div>

              {billPayments.length > 0 && (
                <>
                  <div className="payslip-section-title">PAYMENT TRANSACTIONS</div>
                  {billPayments.map(p => (
                    <div className="payslip-row" key={p.id}>
                      <span>{p.paymentDate?.toString()} — {p.paymentMethod}</span>
                      <span>{fmt(p.amountPaid)} RWF</span>
                    </div>
                  ))}
                </>
              )}

              <div style={{ marginTop: "3rem", fontSize: "0.73rem", textAlign: "center", borderTop: "1px dashed #9ca3af", paddingTop: "1rem", color: "#6b7280" }}>
                System generated document — no signature required.
              </div>
            </div>
          </div>
        </div>
      )}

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

// ── Tiny shared style constants ───────────────────────────────────────────────
const sub: React.CSSProperties  = { color: "var(--text-muted)", fontSize: "0.875rem" };
const mono: React.CSSProperties = { fontFamily: "monospace" };
const sm: React.CSSProperties   = { padding: "0.3rem 0.65rem", fontSize: "0.8rem" };
const btnRow: React.CSSProperties = { display: "flex", gap: "0.5rem", alignItems: "center" };
const rowBetween: React.CSSProperties = { display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" };

// ── Tiny sub-components ───────────────────────────────────────────────────────
function SBtn({ label, active, onClick }: { label: string; active: boolean; onClick: () => void }) {
  return (
    <button className={`sidebar-btn ${active ? "active" : ""}`} onClick={onClick}>{label}</button>
  );
}

function EmptyRow({ cols, text = "No records found" }: { cols: number; text?: string }) {
  return <tr><td colSpan={cols} style={{ textAlign: "center", color: "var(--text-muted)", padding: "2rem" }}>{text}</td></tr>;
}

function StatusBadge({ s, active = "ACTIVE", inactive }: { s: string; active?: string; inactive?: string }) {
  const isActive = s === active;
  return <span className={`badge ${isActive ? "badge-active" : "badge-inactive"}`}>{s}</span>;
}

function MeterTypeBadge({ t }: { t: string }) {
  const isWater = t === "WATER";
  return (
    <span className="badge" style={{
      background: isWater ? "rgba(6,182,212,0.15)" : "rgba(245,158,11,0.15)",
      color: isWater ? "var(--accent)" : "var(--warning)",
      border: `1px solid ${isWater ? "rgba(6,182,212,0.3)" : "rgba(245,158,11,0.3)"}`,
    }}>
      {isWater ? "💧 WATER" : "⚡ ELECTRICITY"}
    </span>
  );
}

function Modal({ title, children, onClose, maxWidth = "600px" }: { title: string; children: React.ReactNode; onClose: () => void; maxWidth?: string }) {
  return (
    <div className="modal-overlay">
      <div className="modal-content" style={{ maxWidth }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
          <h3 style={{ margin: 0 }}>{title}</h3>
          <button onClick={onClose} style={{ background: "none", border: "none", color: "var(--text-muted)", fontSize: "1.25rem", cursor: "pointer" }}>✕</button>
        </div>
        {children}
      </div>
    </div>
  );
}

function Grid2({ children }: { children: React.ReactNode }) {
  return <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>{children}</div>;
}

function FG({ label, children, style }: { label: string; children: React.ReactNode; style?: React.CSSProperties }) {
  return (
    <div className="form-group" style={style}>
      <label>{label}</label>
      {children}
    </div>
  );
}

function ModalActions({ onCancel, label }: { onCancel: () => void; label: string }) {
  return (
    <div style={{ display: "flex", gap: "1rem", marginTop: "1.5rem" }}>
      <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={onCancel}>Cancel</button>
      <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>{label}</button>
    </div>
  );
}
