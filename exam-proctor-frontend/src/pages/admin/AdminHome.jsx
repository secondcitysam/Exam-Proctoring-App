// src/pages/admin/AdminHome.jsx
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import client from "../../api/client";
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import { RetroButton } from "../../components/RetroInput";
import { logout } from "../../auth/logout";

function FeatureCard({ title, description, onOpen }) {
  return (
    <RetroCard className="flex flex-col gap-2">
      <h3 className="m-0 text-lg font-semibold">{title}</h3>
      <p className="m-0 text-sm text-neutral-600">{description}</p>
      <div className="mt-auto">
        <RetroButton onClick={onOpen}>Open</RetroButton>
      </div>
    </RetroCard>
  );
}

export default function AdminHome() {
  const nav = useNavigate();
  const [loading, setLoading] = useState(true);
  const [ok, setOk] = useState(false);
  const [me, setMe] = useState(null);

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = Array.isArray(data?.roles) ? data.roles : [];
        const isAdmin = roles.includes("ROLE_ADMIN");
        if (!isAdmin || !data.registrationComplete) {
          nav("/login", { replace: true });
          return;
        }
        setOk(true);
        setMe(data);
      } catch {
        nav("/login", { replace: true });
      } finally {
        setLoading(false);
      }
    })();
  }, [nav]);

  if (loading) return <div className="p-6">Loading…</div>;
  if (!ok) return null;

  return (
    <PageShell title="Admin Home">
      {/* top row: signed-in + logout (kept consistent with your retro pages) */}
      <div className="mb-4 flex items-baseline justify-between">
        <div className="text-neutral-600">
          {me && (
            <span>
              Signed in as <strong>{me.username}</strong>
            </span>
          )}
        </div>
        <RetroButton
          onClick={() => logout(true)}
          title="Logout"
        >
          Logout
        </RetroButton>
      </div>

      <p className="mb-3 text-neutral-600">Choose a feature to manage:</p>

      {/* feature grid */}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        <FeatureCard
          title="Manage Departments"
          description="Add, edit, or delete departments (code & name)."
          onOpen={() => nav("/admin/departments")}
        />
        <FeatureCard
          title="Manage Subjects"
          description="Create subjects (course code & name) under departments."
          onOpen={() => nav("/admin/subjects")}
        />
        <FeatureCard
          title="Manage Tests"
          description="Create tests per subject with code, name, start time, duration, passing marks."
          onOpen={() => nav("/admin/tests")}
        />
        <FeatureCard
          title="Manage Questions"
          description="Add MCQs per test, set marks, navigate questions, and proctoring settings."
          onOpen={() => nav("/admin/questions")}
        />
        <FeatureCard
          title="Fetch Data / Reports"
          description="See who attempted, warnings with evidence, auto-submitted list."
          onOpen={() => nav("/admin/reports")}
        />
      </div>
    </PageShell>
  );
}
