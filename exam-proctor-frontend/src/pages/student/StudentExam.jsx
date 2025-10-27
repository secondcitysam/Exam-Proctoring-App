import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import client from "../../api/client";
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import { RetroButton } from "../../components/RetroInput";

export default function StudentExam() {
  const { testId } = useParams();
  const nav = useNavigate();
  const [me, setMe] = useState(null);
  const [err, setErr] = useState("");
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data.roles || [];
        if (!roles.includes("ROLE_STUDENT")) { nav("/login",{replace:true}); return; }
        if (!testId) { nav("/student/home",{replace:true}); return; }
        setMe(data);
      } catch { nav("/login",{replace:true}); }
    })();
  }, [nav, testId]);

  function onEnter() { setErr(""); setLoading(true); nav(`/student/exams/${testId}/take`, { replace:true }); }

  if (!me) return <div className="p-6 text-white/80">Loading…</div>;

  return (
    <PageShell title={`Exam #${testId}`}>
      <p className="mb-2"><Link to="/student/home" className="text-white/70 hover:text-phosphor">← Back</Link></p>
      {err && <div className="mb-3 text-red-400">{err}</div>}

      <RetroCard>
        <h3 className="mb-2 font-mono text-white">Enter Exam</h3>
        <p className="text-white/70">You’ll be asked to verify your face (camera + uploaded photo). After verification, the exam starts automatically.</p>
        <RetroButton onClick={onEnter} disabled={loading} className="mt-3">
          {loading ? "Opening…" : "Enter Exam"}
        </RetroButton>
      </RetroCard>
    </PageShell>
  );
}
