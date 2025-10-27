// src/pages/Login.jsx
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import client from "../api/client";
import PageShell from "../components/PageShell";
import RetroCard from "../components/RetroCard";
import { RetroInput, RetroButton } from "../components/RetroInput";
import { useAuth } from "../context/AuthContext";

export default function Login() {
  const nav = useNavigate();
  const { login } = useAuth();

  const [username, setU] = useState("");
  const [password, setP] = useState("");
  const [loading, setLoading] = useState(false);
  const [err, setErr] = useState("");

  async function onSubmit(e) {
    e.preventDefault();
    setErr("");
    setLoading(true);

    try {
      // clean any stale auth first
      try {
        localStorage.removeItem("access_token");
        delete client.defaults.headers.common.Authorization;
      } catch {}

      // 1) login
      const { data } = await client.post("/api/auth/login", { username, password });
      if (!data?.token) throw new Error("No token returned");

      // 2) persist & set axios default immediately (prevents race on /me)
      localStorage.setItem("access_token", data.token);
      client.defaults.headers.common.Authorization = `Bearer ${data.token}`;
      login?.(data.token); // if your context tracks auth

      // 3) fetch profile
      const me = (await client.get(`/api/auth/me?ts=${Date.now()}`)).data;
      const roles = Array.isArray(me?.roles) ? me.roles : [];

      const isAdmin = roles.includes("ROLE_ADMIN");
      const isStudent = roles.includes("ROLE_STUDENT");

      // 4) route by role + registration status
      if (isAdmin) {
        if (!me.registrationComplete) {
          nav("/register/admin/step2", { replace: true });
        } else {
          nav("/admin/home", { replace: true });
        }
        return;
      }

      if (isStudent) {
        if (!me.registrationComplete) {
          nav("/register/student/step2", { replace: true });
        } else {
          nav("/student/home", { replace: true });
        }
        return;
      }

      setErr("Unknown role for this account.");
    } catch (e) {
      // Show backend error if provided
      setErr(e?.response?.data?.error || e?.message || "Login failed");
    } finally {
      setLoading(false);
    }
  }

  return (
    <PageShell title="Login">
      {err && <div className="mb-3 text-red-400">{err}</div>}

      <RetroCard className="max-w-md">
        <form onSubmit={onSubmit} className="grid gap-3">
          <RetroInput
            name="username"
            placeholder="Username"
            value={username}
            onChange={(e) => setU(e.target.value)}
            required
            autoComplete="username"
            autoCapitalize="none"
            spellCheck={false}
          />
          <RetroInput
            name="password"
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) => setP(e.target.value)}
            required
            autoComplete="current-password"
          />

          <RetroButton type="submit" disabled={loading}>
            {loading ? "Signing in…" : "Login"}
          </RetroButton>
        </form>
      </RetroCard>
    </PageShell>
  );
}
