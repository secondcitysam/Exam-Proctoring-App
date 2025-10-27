import { useState } from "react";
import client from "../api/client.js";
import { useAuth } from "../context/AuthContext.jsx";
import { useNavigate } from "react-router-dom";

// Retro kit
import PageShell from "../components/PageShell";
import RetroCard from "../components/RetroCard";
import { RetroInput, RetroButton } from "../components/RetroInput";

export default function RegisterStep1() {
  const [form, setForm] = useState({
    email: "",
    username: "",
    password: "",
    confirmPassword: "",
    role: "ADMIN",
  });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const { login } = useAuth();
  const navigate = useNavigate();

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      // Clear any stale token
      try {
        localStorage.removeItem("access_token");
        delete client.defaults.headers.common.Authorization;
      } catch {}

      // 1) Register user
      const { data } = await client.post("/api/auth/register/step1", form);
      if (!data?.token) throw new Error("No token returned from server");

      // 2) Save & set token
      localStorage.setItem("access_token", data.token);
      client.defaults.headers.common.Authorization = `Bearer ${data.token}`;
      login?.(data.token);

      // 3) Fetch profile
      const me = (await client.get(`/api/auth/me?ts=${Date.now()}`)).data;
      const roles = Array.isArray(me?.roles) ? me.roles : [];

      const isAdmin = roles.includes("ROLE_ADMIN");
      const isStudent = roles.includes("ROLE_STUDENT");

      // 4) Route user
      if (isAdmin) {
        if (!me.registrationComplete) navigate("/register/admin/step2", { replace: true });
        else navigate("/admin/home", { replace: true });
        return;
      }

      if (isStudent) {
        if (!me.registrationComplete) navigate("/register/student/step2", { replace: true });
        else navigate("/student/home", { replace: true });
        return;
      }

      setError("Unknown role for this account.");
    } catch (err) {
      setError(err?.response?.data?.error || err?.message || "Registration failed");
    } finally {
      setLoading(false);
    }
  };

  return (
    <PageShell title="Sign Up — Step 1">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      <RetroCard className="max-w-xl">
        <form onSubmit={onSubmit} className="grid gap-3">
          <RetroInput
            name="email"
            type="email"
            placeholder="Email"
            value={form.email}
            onChange={onChange}
            required
          />
          <RetroInput
            name="username"
            placeholder="Username"
            value={form.username}
            onChange={onChange}
            required
          />
          <RetroInput
            name="password"
            type="password"
            placeholder="Password (min 8)"
            value={form.password}
            onChange={onChange}
            required
          />
          <RetroInput
            name="confirmPassword"
            type="password"
            placeholder="Re-enter Password"
            value={form.confirmPassword}
            onChange={onChange}
            required
          />

          <div className="flex items-center gap-6 text-white/80">
            <label>
              <input
                type="radio"
                name="role"
                value="ADMIN"
                checked={form.role === "ADMIN"}
                onChange={onChange}
                className="mr-2 h-4 w-4 accent-phosphor"
              />
              Admin
            </label>
            <label>
              <input
                type="radio"
                name="role"
                value="STUDENT"
                checked={form.role === "STUDENT"}
                onChange={onChange}
                className="mr-2 h-4 w-4 accent-phosphor"
              />
              Student
            </label>
          </div>

          <RetroButton type="submit" disabled={loading}>
            {loading ? "Creating Account…" : "Continue"}
          </RetroButton>
        </form>
      </RetroCard>
    </PageShell>
  );
}
