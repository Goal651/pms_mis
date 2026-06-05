"use client";

import React, { useState, useEffect } from "react";
import { useRouter } from "next/navigation";

const BACKEND_URL = "http://localhost:8080";

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [otpCode, setOtpCode] = useState("");
  const [step, setStep] = useState<"credentials" | "otp">("credentials");
  const [toast, setToast] = useState<{ message: string; type: "success" | "error" | "info" } | null>(null);

  useEffect(() => {
    const savedUser = localStorage.getItem("ubs_user");
    if (savedUser) router.push("/dashboard");
  }, [router]);

  const showToast = (message: string, type: "success" | "error" | "info" = "success") => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 4000);
  };

  const handleInitiateLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await fetch(`${BACKEND_URL}/api/auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, password }),
      });
      const data = await res.json();
      if (data.success) {
        setStep("otp");
        showToast("OTP sent to your email. Please check your inbox.", "info");
      } else {
        showToast(data.message || "Invalid credentials", "error");
      }
    } catch {
      showToast("Backend server offline or network error", "error");
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await fetch(`${BACKEND_URL}/api/auth/verify-otp`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, code: otpCode }),
      });
      const data = await res.json();
      if (data.success && data.data) {
        localStorage.setItem("ubs_user", JSON.stringify(data.data));
        showToast("Login successful!");
        router.push("/dashboard");
      } else {
        showToast(data.message || "Invalid or expired OTP", "error");
      }
    } catch {
      showToast("OTP verification failed", "error");
    }
  };

  return (
    <div style={{ minHeight: "100vh", display: "flex", flexDirection: "column" }}>
      <header>
        <div className="app-title">
          <span>⚡</span> Utility Billing System
        </div>
      </header>

      <main style={{ display: "flex", alignItems: "center", justifyContent: "center" }}>
        {toast && (
          <div className={`toast toast-${toast.type}`}>
            <span>{toast.type === "success" ? "✅" : toast.type === "error" ? "❌" : "ℹ️"}</span>
            {toast.message}
          </div>
        )}

        {step === "credentials" ? (
          <div className="glass auth-card">
            <h2 style={{ marginBottom: "0.5rem" }}>Sign In</h2>
            <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginBottom: "1.5rem" }}>
              Enter your email and password to receive a one-time code
            </p>
            <form onSubmit={handleInitiateLogin}>
              <div className="form-group">
                <label htmlFor="email-field">Email Address</label>
                <input
                  id="email-field"
                  type="email"
                  placeholder="user@example.com"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                />
              </div>
              <div className="form-group" style={{ marginBottom: "2rem" }}>
                <label htmlFor="password-field">Password</label>
                <input
                  id="password-field"
                  type="password"
                  placeholder="••••••••"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                />
              </div>
              <button type="submit" className="btn btn-primary" style={{ width: "100%" }}>
                Request OTP Code
              </button>
            </form>
          </div>
        ) : (
          <div className="glass auth-card">
            <h2 style={{ marginBottom: "0.5rem" }}>Verify OTP</h2>
            <p style={{ color: "var(--text-muted)", fontSize: "0.9rem", marginBottom: "1.5rem" }}>
              Enter the 6-digit code sent to <strong>{email}</strong>
            </p>
            <form onSubmit={handleVerifyOtp}>
              <div className="form-group" style={{ marginBottom: "2rem" }}>
                <label htmlFor="otp-field">6-digit OTP Code</label>
                <input
                  id="otp-field"
                  type="text"
                  placeholder="000000"
                  maxLength={6}
                  required
                  value={otpCode}
                  onChange={(e) => setOtpCode(e.target.value)}
                />
              </div>
              <div style={{ display: "flex", gap: "1rem" }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  style={{ flex: 1 }}
                  onClick={() => setStep("credentials")}
                >
                  Back
                </button>
                <button type="submit" className="btn btn-primary" style={{ flex: 2 }}>
                  Verify & Enter
                </button>
              </div>
            </form>
          </div>
        )}
      </main>
    </div>
  );
}
