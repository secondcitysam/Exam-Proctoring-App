import { useEffect, useState } from "react";
import client from "../api/client.js";
import { useNavigate } from "react-router-dom";

// Retro kit
import PageShell from "../components/PageShell";
import RetroCard from "../components/RetroCard";
import { RetroInput, RetroButton } from "../components/RetroInput";

export default function AdminStep2() {
  const [ok, setOk] = useState(false);
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState({ collegeName: "", customId: "" });
  const [error, setError] = useState("");
  const navigate = useNavigate();

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data.roles || [];
        const isAdmin = roles.includes("ROLE_ADMIN");
        if (!isAdmin || data.registrationComplete || data.hasCollege) {
          navigate("/admin/departments", { replace: true });
          return;
        }
        setOk(true);
      } catch {
        navigate("/login", { replace: true });
      } finally {
        setLoading(false);
      }
    })();
  }, [navigate]);

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onSubmit = async (e) => {
    e.preventDefault();
    setError("");
    try {
      await client.post("/api/auth/register/admin/step2", form);
      navigate("/admin/home",{replace: true});
    } catch (err) {
      setError(err?.response?.data?.error || "Failed to complete admin step-2");
    }
  };

  if (loading) return <div className="p-6 text-white/80">Checking permissions…</div>;
  if (!ok) return null;

  return (
    <PageShell title="Admin — Step 2: Register College">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      <RetroCard className="max-w-md">
        <form onSubmit={onSubmit} className="grid gap-3">
          <RetroInput name="collegeName" placeholder="College Name" value={form.collegeName} onChange={onChange} required />
          <RetroInput name="customId" placeholder="Custom ID (unique)" value={form.customId} onChange={onChange} required />
          <RetroButton type="submit">Finish Setup</RetroButton>
        </form>
      </RetroCard>
    </PageShell>
  );
}
