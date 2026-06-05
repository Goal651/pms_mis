"use client";

import React, { useState, useEffect } from "react";
import { useRouter } from "next/navigation";

const BACKEND_URL = "http://localhost:8080";

interface User {
  token: string;
  userId: number;
  firstName: string;
  lastName: string;
  email: string;
  code: string;
  roles: string[];
}

interface Employee {
  id?: number;
  employeeId?: string;
  firstName: string;
  lastName: string;
  email: string;
  district: string;
  mobile: string;
  dateOfBirth: string;
  department: string;
  position: string;
  baseSalary: number;
  status: "ACTIVE" | "INACTIVE";
  joiningDate: string;
}

interface Deduction {
  id?: number;
  deductionName: string;
  percentage: number;
}

interface Payslip {
  id: number;
  employeeId: string;
  employeeName: string;
  baseSalary: number;
  houseAmount: number;
  transportAmount: number;
  grossSalary: number;
  employeeTaxAmount: number;
  pensionAmount: number;
  medicalInsuranceAmount: number;
  othersAmount: number;
  netSalary: number;
  status: "PENDING" | "PAID";
  month: number;
  year: number;
}

interface DBMessage {
  id: number;
  employee: {
    id: number;
    firstName: string;
    lastName: string;
    employeeId: string;
  };
  message: string;
  monthYear: string;
  sentAt: string;
}

export default function DashboardPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [activeTab, setActiveTab] = useState<string>("employees");

  // Domain data
  const [employees, setEmployees] = useState<Employee[]>([]);
  const [deductions, setDeductions] = useState<Deduction[]>([]);
  const [payslips, setPayslips] = useState<Payslip[]>([]);
  const [messages, setMessages] = useState<DBMessage[]>([]);
  const [myPayslips, setMyPayslips] = useState<Payslip[]>([]);
  const [myPending, setMyPending] = useState<Payslip[]>([]);
  const [myProfile, setMyProfile] = useState<Employee | null>(null);

  // Forms and Modals state
  const [showEmployeeModal, setShowEmployeeModal] = useState(false);
  const [editingEmployee, setEditingEmployee] = useState<Employee | null>(null);
  const [employeeForm, setEmployeeForm] = useState<Employee>({
    firstName: "",
    lastName: "",
    email: "",
    district: "",
    mobile: "",
    dateOfBirth: "",
    department: "",
    position: "",
    baseSalary: 0,
    status: "ACTIVE",
    joiningDate: "",
  });

  const [showDeductionModal, setShowDeductionModal] = useState(false);
  const [editingDeduction, setEditingDeduction] = useState<Deduction | null>(null);
  const [deductionForm, setDeductionForm] = useState<Deduction>({
    deductionName: "",
    percentage: 0,
  });

  const [payrollMonth, setPayrollMonth] = useState<number>(new Date().getMonth() + 1);
  const [payrollYear, setPayrollYear] = useState<number>(new Date().getFullYear());
  const [showPayslipModal, setShowPayslipModal] = useState<Payslip | null>(null);

  const [toast, setToast] = useState<{ message: string; type: "success" | "error" | "info" } | null>(null);

  const showToast = (message: string, type: "success" | "error" | "info" = "success") => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 4000);
  };

  // Load and verify auth
  useEffect(() => {
    const savedUser = localStorage.getItem("pms_user");
    if (!savedUser) {
      router.push("/login");
    } else {
      const parsed = JSON.parse(savedUser);
      setUser(parsed);
      setInitialTab(parsed.roles);
    }
  }, [router]);

  const setInitialTab = (roles: string[]) => {
    if (roles.includes("ROLE_ADMIN")) {
      setActiveTab("payroll");
    } else if (roles.includes("ROLE_MANAGER")) {
      setActiveTab("employees");
    } else {
      setActiveTab("my-payslips");
    }
  };

  // Fetch data depending on active tab
  useEffect(() => {
    if (user) {
      if (activeTab === "employees" && (user.roles.includes("ROLE_MANAGER") || user.roles.includes("ROLE_ADMIN"))) {
        fetchEmployees();
      } else if (activeTab === "deductions" && (user.roles.includes("ROLE_ADMIN") || user.roles.includes("ROLE_MANAGER"))) {
        fetchDeductions();
      } else if (activeTab === "payroll") {
        fetchPayroll(payrollMonth, payrollYear);
      } else if (activeTab === "messages" && user.roles.includes("ROLE_ADMIN")) {
        fetchMessages();
      } else if (activeTab === "my-payslips" && user.roles.includes("ROLE_EMPLOYEE")) {
        fetchMyPayslips();
      } else if (activeTab === "my-pending" && user.roles.includes("ROLE_EMPLOYEE")) {
        fetchMyPending();
      } else if (activeTab === "my-details" && user.roles.includes("ROLE_EMPLOYEE")) {
        fetchMyProfile();
      }
    }
  }, [activeTab, user]);

  const handleLogout = () => {
    localStorage.removeItem("pms_user");
    router.push("/login");
  };

  // Generic Request Helper
  const apiFetch = async (endpoint: string, options: RequestInit = {}) => {
    const savedUser = localStorage.getItem("pms_user");
    if (!savedUser) return null;
    const token = JSON.parse(savedUser).token;

    const headers = {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
      ...options.headers,
    };
    try {
      const res = await fetch(`${BACKEND_URL}${endpoint}`, { ...options, headers });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.message || "Request failed");
      }
      return data;
    } catch (err: any) {
      showToast(err.message || "Network request failed", "error");
      return null;
    }
  };

  // Employees CRUD
  const fetchEmployees = async () => {
    const data = await apiFetch("/api/employees");
    if (data && data.success) setEmployees(data.data);
  };

  const handleSaveEmployee = async (e: React.FormEvent) => {
    e.preventDefault();
    const isEdit = !!editingEmployee?.id;
    const url = isEdit ? `/api/employees/${editingEmployee?.id}` : "/api/employees";
    const method = isEdit ? "PUT" : "POST";

    const data = await apiFetch(url, {
      method,
      body: JSON.stringify(employeeForm),
    });

    if (data && data.success) {
      showToast(`Employee ${isEdit ? "updated" : "created"} successfully`);
      setShowEmployeeModal(false);
      fetchEmployees();
    }
  };

  const openEditEmployee = (emp: Employee) => {
    setEditingEmployee(emp);
    setEmployeeForm({ ...emp });
    setShowEmployeeModal(true);
  };

  const openCreateEmployee = () => {
    setEditingEmployee(null);
    setEmployeeForm({
      firstName: "",
      lastName: "",
      email: "",
      district: "",
      mobile: "",
      dateOfBirth: "",
      department: "",
      position: "",
      baseSalary: 0,
      status: "ACTIVE",
      joiningDate: "",
    });
    setShowEmployeeModal(true);
  };

  const handleDeleteEmployee = async (id: number) => {
    if (!confirm("Are you sure you want to delete this employee?")) return;
    const data = await apiFetch(`/api/employees/${id}`, { method: "DELETE" });
    if (data && data.success) {
      showToast("Employee deleted successfully");
      fetchEmployees();
    }
  };

  // Deductions CRUD
  const fetchDeductions = async () => {
    const data = await apiFetch("/api/deductions");
    if (data && data.success) setDeductions(data.data);
  };

  const handleSaveDeduction = async (e: React.FormEvent) => {
    e.preventDefault();
    const isEdit = !!editingDeduction?.id;
    const url = isEdit ? `/api/deductions/${editingDeduction?.id}` : "/api/deductions";
    const method = isEdit ? "PUT" : "POST";

    const data = await apiFetch(url, {
      method,
      body: JSON.stringify(deductionForm),
    });

    if (data && data.success) {
      showToast(`Deduction ${isEdit ? "updated" : "created"} successfully`);
      setShowDeductionModal(false);
      fetchDeductions();
    }
  };

  const openEditDeduction = (ded: Deduction) => {
    setEditingDeduction(ded);
    setDeductionForm({ ...ded });
    setShowDeductionModal(true);
  };

  const openCreateDeduction = () => {
    setEditingDeduction(null);
    setDeductionForm({ deductionName: "", percentage: 0 });
    setShowDeductionModal(true);
  };

  const handleDeleteDeduction = async (id: number) => {
    if (!confirm("Are you sure you want to delete this deduction?")) return;
    const data = await apiFetch(`/api/deductions/${id}`, { method: "DELETE" });
    if (data && data.success) {
      showToast("Deduction deleted successfully");
      fetchDeductions();
    }
  };

  // Payroll / Payslips
  const fetchPayroll = async (month: number, year: number) => {
    const data = await apiFetch(`/api/payroll?month=${month}&year=${year}`);
    if (data && data.success) setPayslips(data.data);
  };

  const handleProcessPayroll = async () => {
    const data = await apiFetch("/api/payroll/process", {
      method: "POST",
      body: JSON.stringify({ month: payrollMonth, year: payrollYear }),
    });
    if (data && data.success) {
      showToast("Payroll processed successfully!");
      fetchPayroll(payrollMonth, payrollYear);
    }
  };

  const handleApprovePayroll = async () => {
    const data = await apiFetch("/api/payroll/approve", {
      method: "PUT",
      body: JSON.stringify({ month: payrollMonth, year: payrollYear }),
    });
    if (data && data.success) {
      showToast("Payroll approved successfully! Messages dispatched.");
      fetchPayroll(payrollMonth, payrollYear);
    }
  };

  // Message Notifications (Admin view)
  const fetchMessages = async () => {
    const data = await apiFetch("/api/messages");
    if (data && data.success) setMessages(data.data);
  };

  // Employee Self Service
  const fetchMyPayslips = async () => {
    const data = await apiFetch("/api/payroll/my-payslips");
    if (data && data.success) setMyPayslips(data.data);
  };

  const fetchMyPending = async () => {
    const data = await apiFetch("/api/payroll/my-pending");
    if (data && data.success) setMyPending(data.data);
  };

  const fetchMyProfile = async () => {
    if (!user) return;
    const data = await apiFetch(`/api/employees/code/${user.code}`);
    if (data && data.success) setMyProfile(data.data);
  };

  const handlePrint = () => {
    window.print();
  };

  if (!user) return null;

  return (
    <>
      <header>
        <div className="app-title">
          <span>🇷🇼</span> PMS Portal — Secondary Schools ERP
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: "1.5rem" }}>
          <span style={{ fontSize: "0.9rem", color: "var(--text-muted)" }}>
            Signed in as: <strong style={{ color: "#fff" }}>{user.firstName} {user.lastName}</strong> ({user.roles.join(", ")})
          </span>
          <button className="btn btn-secondary" style={{ padding: "0.5rem 1rem" }} onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      <main>
        {toast && (
          <div className={`toast toast-${toast.type}`}>
            <span>{toast.type === "success" ? "✅" : toast.type === "error" ? "❌" : "ℹ️"}</span>
            {toast.message}
          </div>
        )}

        <div className="dashboard-grid">
          {/* SIDEBAR NAVIGATION */}
          <aside className="glass sidebar">
            <div style={{ fontSize: "0.8rem", color: "var(--text-muted)", padding: "0 0.5rem 0.5rem", textTransform: "uppercase", fontWeight: 700 }}>
              Menu Options
            </div>

            {(user.roles.includes("ROLE_MANAGER") || user.roles.includes("ROLE_ADMIN")) && (
              <>
                <button
                  className={`sidebar-btn ${activeTab === "employees" ? "active" : ""}`}
                  onClick={() => setActiveTab("employees")}
                >
                  👥 Employees Management
                </button>
                <button
                  className={`sidebar-btn ${activeTab === "deductions" ? "active" : ""}`}
                  onClick={() => setActiveTab("deductions")}
                >
                  💰 Deductions & Taxes
                </button>
                <button
                  className={`sidebar-btn ${activeTab === "payroll" ? "active" : ""}`}
                  onClick={() => setActiveTab("payroll")}
                >
                  📋 Payroll & Payslips
                </button>
              </>
            )}

            {user.roles.includes("ROLE_ADMIN") && (
              <button
                className={`sidebar-btn ${activeTab === "messages" ? "active" : ""}`}
                onClick={() => setActiveTab("messages")}
              >
                💬 Dispatch Messages Log
              </button>
            )}

            {user.roles.includes("ROLE_EMPLOYEE") && (
              <>
                <button
                  className={`sidebar-btn ${activeTab === "my-payslips" ? "active" : ""}`}
                  onClick={() => setActiveTab("my-payslips")}
                >
                  📄 View My Payslips
                </button>
                <button
                  className={`sidebar-btn ${activeTab === "my-pending" ? "active" : ""}`}
                  onClick={() => setActiveTab("my-pending")}
                >
                  ⏳ Pending Payments
                </button>
                <button
                  className={`sidebar-btn ${activeTab === "my-details" ? "active" : ""}`}
                  onClick={() => setActiveTab("my-details")}
                >
                  👤 My Personal Details
                </button>
              </>
            )}
          </aside>

          {/* MAIN CONTENT AREA */}
          <div className="content-area">
            {/* === TAB: EMPLOYEES === */}
            {activeTab === "employees" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Employees Directory</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>
                      Overview of active and inactive staff members
                    </p>
                  </div>
                  {user.roles.includes("ROLE_MANAGER") && (
                    <button className="btn btn-primary" onClick={openCreateEmployee}>
                      + Add Employee
                    </button>
                  )}
                </div>

                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th>
                        <th>Name</th>
                        <th>Email</th>
                        <th>Department</th>
                        <th>Position</th>
                        <th>Base Salary</th>
                        <th>Status</th>
                        {user.roles.includes("ROLE_MANAGER") && <th>Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {employees.map((emp) => (
                        <tr key={emp.id}>
                          <td style={{ fontWeight: 600 }}>{emp.employeeId}</td>
                          <td>{emp.firstName} {emp.lastName}</td>
                          <td>{emp.email}</td>
                          <td>{emp.department}</td>
                          <td>{emp.position}</td>
                          <td>{emp.baseSalary?.toLocaleString()} FRW</td>
                          <td>
                            <span className={`badge ${emp.status === "ACTIVE" ? "badge-active" : "badge-inactive"}`}>
                              {emp.status}
                            </span>
                          </td>
                          {user.roles.includes("ROLE_MANAGER") && (
                            <td>
                              <div style={{ display: "flex", gap: "0.5rem" }}>
                                <button className="btn btn-secondary" style={{ padding: "0.35rem 0.75rem", fontSize: "0.85rem" }} onClick={() => openEditEmployee(emp)}>
                                  Edit
                                </button>
                                <button className="btn btn-danger" style={{ padding: "0.35rem 0.75rem", fontSize: "0.85rem" }} onClick={() => emp.id && handleDeleteEmployee(emp.id)}>
                                  Delete
                                </button>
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

            {/* === TAB: DEDUCTIONS === */}
            {activeTab === "deductions" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Deductions & Taxes Configurations</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>
                      Tax rates and allowances used during payroll processing
                    </p>
                  </div>
                  {user.roles.includes("ROLE_ADMIN") && (
                    <button className="btn btn-primary" onClick={openCreateDeduction}>
                      + Add Deduction
                    </button>
                  )}
                </div>

                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Deduction / Allowance Name</th>
                        <th>Percentage (%)</th>
                        {user.roles.includes("ROLE_ADMIN") && <th>Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {deductions.map((ded) => (
                        <tr key={ded.id}>
                          <td style={{ fontWeight: 600 }}>{ded.deductionName}</td>
                          <td>{ded.percentage}%</td>
                          {user.roles.includes("ROLE_ADMIN") && (
                            <td>
                              <div style={{ display: "flex", gap: "0.5rem" }}>
                                <button className="btn btn-secondary" style={{ padding: "0.35rem 0.75rem", fontSize: "0.85rem" }} onClick={() => openEditDeduction(ded)}>
                                  Edit
                                </button>
                                <button className="btn btn-danger" style={{ padding: "0.35rem 0.75rem", fontSize: "0.85rem" }} onClick={() => ded.id && handleDeleteDeduction(ded.id)}>
                                  Delete
                                </button>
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

            {/* === TAB: PAYROLL === */}
            {activeTab === "payroll" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: "1rem", marginBottom: "1.5rem" }}>
                  <div>
                    <h2>Payroll Process Panel</h2>
                    <p style={{ color: "var(--text-muted)", fontSize: "0.9rem" }}>
                      Generate and approve monthly salary slips
                    </p>
                  </div>
                  <div style={{ display: "flex", gap: "0.75rem", alignItems: "center" }}>
                    <select style={{ width: "120px" }} value={payrollMonth} onChange={(e) => setPayrollMonth(parseInt(e.target.value))}>
                      {Array.from({ length: 12 }, (_, i) => i + 1).map((m) => (
                        <option key={m} value={m}>Month {m}</option>
                      ))}
                    </select>
                    <input
                      type="number"
                      style={{ width: "100px" }}
                      value={payrollYear}
                      onChange={(e) => setPayrollYear(parseInt(e.target.value))}
                    />
                    <button className="btn btn-secondary" onClick={() => fetchPayroll(payrollMonth, payrollYear)}>
                      View
                    </button>
                    {user.roles.includes("ROLE_MANAGER") && (
                      <button className="btn btn-primary" onClick={handleProcessPayroll}>
                        Process Payroll
                      </button>
                    )}
                    {user.roles.includes("ROLE_ADMIN") && (
                      <button className="btn btn-success" onClick={handleApprovePayroll}>
                        Approve & Pay
                      </button>
                    )}
                  </div>
                </div>

                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Emp ID</th>
                        <th>Name</th>
                        <th>Base Salary</th>
                        <th>House Allowance</th>
                        <th>Transport</th>
                        <th>Gross Salary</th>
                        <th>Taxes & Pension</th>
                        <th>Net Salary</th>
                        <th>Status</th>
                        <th>Payslip</th>
                      </tr>
                    </thead>
                    <tbody>
                      {payslips.map((pay) => {
                        const totalDeductions = pay.employeeTaxAmount + pay.pensionAmount + pay.medicalInsuranceAmount + pay.othersAmount;
                        return (
                          <tr key={pay.id}>
                            <td style={{ fontWeight: 600 }}>{pay.employeeId}</td>
                            <td>{pay.employeeName}</td>
                            <td>{pay.baseSalary?.toLocaleString()}</td>
                            <td>{pay.houseAmount?.toLocaleString()}</td>
                            <td>{pay.transportAmount?.toLocaleString()}</td>
                            <td style={{ color: "var(--accent)" }}>{pay.grossSalary?.toLocaleString()}</td>
                            <td style={{ color: "var(--danger)" }}>-{totalDeductions?.toLocaleString()}</td>
                            <td style={{ fontWeight: "bold", color: "var(--success)" }}>{pay.netSalary?.toLocaleString()} FRW</td>
                            <td>
                              <span className={`badge ${pay.status === "PAID" ? "badge-paid" : "badge-pending"}`}>
                                {pay.status}
                              </span>
                            </td>
                            <td>
                              <button className="btn btn-secondary" style={{ padding: "0.25rem 0.5rem", fontSize: "0.8rem" }} onClick={() => setShowPayslipModal(pay)}>
                                View Details
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                      {payslips.length === 0 && (
                        <tr>
                          <td colSpan={10} style={{ textAlign: "center", color: "var(--text-muted)" }}>
                            No payroll computed for this period. Run "Process Payroll" above.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* === TAB: DISPATCHED MESSAGES === */}
            {activeTab === "messages" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <h2>Dispatch Messages Log (PostgreSQL Routines Trigger)</h2>
                <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginBottom: "1.5rem" }}>
                  Messages logged automatically via the DBMS level trigger on payroll insertions / approvals.
                </p>

                <div style={{ display: "flex", flexDirection: "column", gap: "1rem" }}>
                  {messages.map((msg) => (
                    <div className="notification-item" key={msg.id}>
                      <div className="notification-header">
                        <span>Employee PK ID: {msg.employee?.id} ({msg.employee?.firstName} {msg.employee?.lastName})</span>
                        <span>Sent at: {new Date(msg.sentAt).toLocaleString()}</span>
                      </div>
                      <p style={{ fontFamily: "monospace", fontSize: "0.95rem", color: "var(--accent)" }}>
                        {msg.message}
                      </p>
                    </div>
                  ))}
                  {messages.length === 0 && (
                    <p style={{ color: "var(--text-muted)", textAlign: "center" }}>No notification messages dispatched yet.</p>
                  )}
                </div>
              </div>
            )}

            {/* === TAB: EMPLOYEE OWN PAYSLIPS === */}
            {activeTab === "my-payslips" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <h2>My Monthly Payslips</h2>
                <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginBottom: "1.5rem" }}>
                  Select and view or print your salary sheets
                </p>

                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Period</th>
                        <th>Gross Salary</th>
                        <th>Total Deductions</th>
                        <th>Net Credit</th>
                        <th>Status</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {myPayslips.map((pay) => {
                        const totalDeductions = pay.employeeTaxAmount + pay.pensionAmount + pay.medicalInsuranceAmount + pay.othersAmount;
                        return (
                          <tr key={pay.id}>
                            <td style={{ fontWeight: 600 }}>{pay.month}/{pay.year}</td>
                            <td>{pay.grossSalary?.toLocaleString()} FRW</td>
                            <td>{totalDeductions?.toLocaleString()} FRW</td>
                            <td style={{ fontWeight: 700, color: "var(--success)" }}>{pay.netSalary?.toLocaleString()} FRW</td>
                            <td>
                              <span className={`badge ${pay.status === "PAID" ? "badge-paid" : "badge-pending"}`}>
                                {pay.status}
                              </span>
                            </td>
                            <td>
                              <button className="btn btn-primary" style={{ padding: "0.35rem 0.75rem", fontSize: "0.85rem" }} onClick={() => setShowPayslipModal(pay)}>
                                View & Print
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                      {myPayslips.length === 0 && (
                        <tr>
                          <td colSpan={6} style={{ textAlign: "center", color: "var(--text-muted)" }}>
                            No payslips found for your account.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* === TAB: EMPLOYEE PENDING PAYMENTS === */}
            {activeTab === "my-pending" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <h2>Pending Salary Payments</h2>
                <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginBottom: "1.5rem" }}>
                  Payments awaiting approval from the Administrator
                </p>

                <div className="table-container">
                  <table>
                    <thead>
                      <tr>
                        <th>Period</th>
                        <th>Expected Net</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {myPending.map((pay) => (
                        <tr key={pay.id}>
                          <td style={{ fontWeight: 600 }}>{pay.month}/{pay.year}</td>
                          <td style={{ fontWeight: 700, color: "var(--warning)" }}>{pay.netSalary?.toLocaleString()} FRW</td>
                          <td>
                            <span className="badge badge-pending">PENDING APPROVAL</span>
                          </td>
                        </tr>
                      ))}
                      {myPending.length === 0 && (
                        <tr>
                          <td colSpan={3} style={{ textAlign: "center", color: "var(--text-muted)" }}>
                            No pending payments. Everything has been paid out!
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* === TAB: EMPLOYEE PROFILE DETAILS === */}
            {activeTab === "my-details" && (
              <div className="glass" style={{ padding: "2rem" }}>
                <h2>My Personal & Professional Details</h2>
                <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginBottom: "1.5rem" }}>
                  Your stored database profile
                </p>

                {myProfile ? (
                  <div className="info-grid">
                    <div className="info-card">
                      <div className="info-label">Employee ID</div>
                      <div className="info-value" style={{ color: "var(--accent)" }}>{myProfile.employeeId}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Full Name</div>
                      <div className="info-value">{myProfile.firstName} {myProfile.lastName}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Email Address</div>
                      <div className="info-value">{myProfile.email}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Mobile Number</div>
                      <div className="info-value">{myProfile.mobile || "N/A"}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">District</div>
                      <div className="info-value">{myProfile.district || "N/A"}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Date of Birth</div>
                      <div className="info-value">{myProfile.dateOfBirth || "N/A"}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Department</div>
                      <div className="info-value">{myProfile.department}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Position</div>
                      <div className="info-value">{myProfile.position}</div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Contract Status</div>
                      <div className="info-value">
                        <span className={`badge ${myProfile.status === "ACTIVE" ? "badge-active" : "badge-inactive"}`}>
                          {myProfile.status}
                        </span>
                      </div>
                    </div>
                    <div className="info-card">
                      <div className="info-label">Joining Date</div>
                      <div className="info-value">{myProfile.joiningDate || "N/A"}</div>
                    </div>
                    <div className="info-card" style={{ gridColumn: "1 / -1" }}>
                      <div className="info-label">Current Base Salary</div>
                      <div className="info-value" style={{ fontSize: "1.5rem", color: "var(--success)" }}>
                        {myProfile.baseSalary?.toLocaleString()} FRW
                      </div>
                    </div>
                  </div>
                ) : (
                  <p style={{ color: "var(--text-muted)" }}>Loading profile...</p>
                )}
              </div>
            )}
          </div>
        </div>
      </main>

      {/* ================= MODAL: EMPLOYEE FORM ================= */}
      {showEmployeeModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>{editingEmployee ? "Edit Employee Profile" : "Register New Employee"}</h3>
            <form onSubmit={handleSaveEmployee} style={{ marginTop: "1.5rem" }}>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group">
                  <label htmlFor="first-name-input">First Name</label>
                  <input
                    id="first-name-input"
                    type="text"
                    required
                    value={employeeForm.firstName}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, firstName: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="last-name-input">Last Name</label>
                  <input
                    id="last-name-input"
                    type="text"
                    required
                    value={employeeForm.lastName}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, lastName: e.target.value })}
                  />
                </div>
              </div>

              <div className="form-group">
                <label htmlFor="emp-email-input">Email Address (RCA account)</label>
                <input
                  id="emp-email-input"
                  type="email"
                  required
                  value={employeeForm.email}
                  onChange={(e) => setEmployeeForm({ ...employeeForm, email: e.target.value })}
                />
              </div>

              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group">
                  <label htmlFor="mobile-input">Mobile</label>
                  <input
                    id="mobile-input"
                    type="text"
                    value={employeeForm.mobile}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, mobile: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="dob-input">Date of Birth</label>
                  <input
                    id="dob-input"
                    type="date"
                    value={employeeForm.dateOfBirth}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, dateOfBirth: e.target.value })}
                  />
                </div>
              </div>

              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group">
                  <label htmlFor="district-input">District</label>
                  <input
                    id="district-input"
                    type="text"
                    value={employeeForm.district}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, district: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="joining-date-input">Joining Date</label>
                  <input
                    id="joining-date-input"
                    type="date"
                    value={employeeForm.joiningDate}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, joiningDate: e.target.value })}
                  />
                </div>
              </div>

              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group">
                  <label htmlFor="dept-input">Department</label>
                  <input
                    id="dept-input"
                    type="text"
                    required
                    value={employeeForm.department}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, department: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="position-input">Position</label>
                  <input
                    id="position-input"
                    type="text"
                    required
                    value={employeeForm.position}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, position: e.target.value })}
                  />
                </div>
              </div>

              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
                <div className="form-group">
                  <label htmlFor="base-salary-input">Base Salary (FRW)</label>
                  <input
                    id="base-salary-input"
                    type="number"
                    required
                    value={employeeForm.baseSalary}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, baseSalary: parseFloat(e.target.value) })}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="status-select">Employment Status</label>
                  <select
                    id="status-select"
                    value={employeeForm.status}
                    onChange={(e) => setEmployeeForm({ ...employeeForm, status: e.target.value as any })}
                  >
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                  </select>
                </div>
              </div>

              <div style={{ display: "flex", gap: "1rem", marginTop: "2rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setShowEmployeeModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>
                  Save Employee
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ================= MODAL: DEDUCTION FORM ================= */}
      {showDeductionModal && (
        <div className="modal-overlay">
          <div className="modal-content" style={{ maxWidth: "450px" }}>
            <h3>{editingDeduction ? "Edit Deduction Rate" : "Add New Deduction Config"}</h3>
            <form onSubmit={handleSaveDeduction} style={{ marginTop: "1.5rem" }}>
              <div className="form-group">
                <label htmlFor="deduction-name-input">Deduction Name</label>
                <input
                  id="deduction-name-input"
                  type="text"
                  required
                  placeholder="e.g. EmployeeTax"
                  value={deductionForm.deductionName}
                  disabled={!!editingDeduction}
                  onChange={(e) => setDeductionForm({ ...deductionForm, deductionName: e.target.value })}
                />
              </div>
              <div className="form-group" style={{ marginBottom: "2rem" }}>
                <label htmlFor="percentage-input">Percentage Rate (%)</label>
                <input
                  id="percentage-input"
                  type="number"
                  step="0.01"
                  required
                  placeholder="e.g. 30"
                  value={deductionForm.percentage}
                  onChange={(e) => setDeductionForm({ ...deductionForm, percentage: parseFloat(e.target.value) })}
                />
              </div>

              <div style={{ display: "flex", gap: "1rem" }}>
                <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setShowDeductionModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>
                  Save Configuration
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ================= MODAL: DETAILED PAYSLIP VIEW ================= */}
      {showPayslipModal && (
        <div className="modal-overlay">
          <div className="modal-content" style={{ maxWidth: "650px", background: "#f3f4f6" }}>
            {/* Action Bar (Not printed) */}
            <div className="no-print" style={{ display: "flex", justifyContent: "space-between", marginBottom: "1rem" }}>
              <button className="btn btn-secondary" onClick={() => setShowPayslipModal(null)}>
                Close
              </button>
              <button className="btn btn-primary" onClick={handlePrint}>
                🖨️ Print Payslip
              </button>
            </div>

            {/* Printable Area */}
            <div className="payslip-container">
              <div className="payslip-header">
                <h2>GOVERNMENT OF RWANDA</h2>
                <h3>PAYSLIP FOR {showPayslipModal.month}/{showPayslipModal.year}</h3>
                <p style={{ marginTop: "0.25rem", fontSize: "0.85rem", color: "#374151" }}>Institution: RCA</p>
              </div>

              <div className="payslip-meta">
                <div>
                  <p><strong>Employee ID:</strong> {showPayslipModal.employeeId}</p>
                  <p><strong>Name:</strong> {showPayslipModal.employeeName}</p>
                </div>
                <div style={{ textAlign: "right" }}>
                  <p><strong>Status:</strong> {showPayslipModal.status}</p>
                  <p><strong>Currency:</strong> RWF</p>
                </div>
              </div>

              <div className="payslip-section-title">EARNINGS</div>
              <div className="payslip-row">
                <span>Base Salary:</span>
                <span>{showPayslipModal.baseSalary?.toLocaleString()}</span>
              </div>
              <div className="payslip-row">
                <span>House Allowance (14%):</span>
                <span>{showPayslipModal.houseAmount?.toLocaleString()}</span>
              </div>
              <div className="payslip-row">
                <span>Transport Allowance (14%):</span>
                <span>{showPayslipModal.transportAmount?.toLocaleString()}</span>
              </div>
              <div className="payslip-row payslip-total">
                <span>GROSS SALARY:</span>
                <span>{showPayslipModal.grossSalary?.toLocaleString()}</span>
              </div>

              <div className="payslip-section-title">DEDUCTIONS & TAXES</div>
              <div className="payslip-row">
                <span>Employee Tax (30%):</span>
                <span>{showPayslipModal.employeeTaxAmount?.toLocaleString()}</span>
              </div>
              <div className="payslip-row">
                <span>Pension (6%):</span>
                <span>{showPayslipModal.pensionAmount?.toLocaleString()}</span>
              </div>
              <div className="payslip-row">
                <span>Medical Insurance (5%):</span>
                <span>{showPayslipModal.medicalInsuranceAmount?.toLocaleString()}</span>
              </div>
              <div className="payslip-row">
                <span>Others (5%):</span>
                <span>{showPayslipModal.othersAmount?.toLocaleString()}</span>
              </div>
              <div className="payslip-row payslip-total">
                <span>TOTAL DEDUCTIONS:</span>
                <span>{(
                  showPayslipModal.employeeTaxAmount +
                  showPayslipModal.pensionAmount +
                  showPayslipModal.medicalInsuranceAmount +
                  showPayslipModal.othersAmount
                ).toLocaleString()}</span>
              </div>

              <div className="payslip-row payslip-total" style={{ fontSize: "1.1rem", borderTop: "2px solid #111827", marginTop: "1rem" }}>
                <span>NET CREDIT:</span>
                <span>{showPayslipModal.netSalary?.toLocaleString()} RWF</span>
              </div>

              <div style={{ marginTop: "3rem", fontSize: "0.8rem", textAlign: "center", borderTop: "1px dashed #9ca3af", paddingTop: "1rem" }}>
                This is a system generated document. No signature required.
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Print Styles */}
      <style jsx global>{`
        @media print {
          body * {
            visibility: hidden;
          }
          .payslip-container, .payslip-container * {
            visibility: visible;
          }
          .payslip-container {
            position: absolute;
            left: 0;
            top: 0;
            width: 100%;
          }
          .no-print {
            display: none !important;
          }
        }
      `}</style>
    </>
  );
}
