import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import client from "../api/client";
import { logout } from "../auth/logout";
import { fetchUpcoming } from "../api/student";
import PageShell from "../components/PageShell";
import RetroCard from "../components/RetroCard";
import DataTable from "../components/DataTable";
import { RetroButton } from "../components/RetroInput";

export default function StudentHome() {
  const nav = useNavigate();
  const [me, setMe] = useState(null);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState("");
  const [upcoming, setUpcoming] = useState([]);

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get(`/api/auth/me?ts=${Date.now()}`);
        const roles = data.roles || [];
        if (!roles.includes("ROLE_STUDENT")) { nav("/login",{replace:true}); return; }
        if (!data.registrationComplete) { nav("/register/student/step2",{replace:true}); return; }
        setMe(data);
        const up = await fetchUpcoming();
        setUpcoming(Array.isArray(up.tests) ? up.tests : []);
      } catch (e) {
        setErr(e?.response?.data?.error || "Failed to load");
      } finally { setLoading(false); }
    })();
  }, [nav]);

  if (loading) return <div className="p-6 text-white/80">Loading…</div>;

  return (
    <PageShell title="Student Home" subtitle={me ? `Welcome, ${me.username}` : ""}>
      <div className="mb-4 flex items-center justify-between">
        <div />
        <Link to="/login" onClick={(e) => { e.preventDefault(); logout(true); }}
          className="text-white/80 hover:text-phosphor">Logout</Link>
      </div>

      {err && <div className="mb-3 text-red-400">{err}</div>}

      <h3 className="mb-2 font-mono text-phosphor">Upcoming Exams</h3>
      {upcoming.length === 0 ? (
        <RetroCard>No upcoming exams found for your department.</RetroCard>
      ) : (
        <RetroCard>
          <DataTable headers={["Test Code","Name","Subject","Dept","Start","Duration","Status","Action"]} minWidth={760}>
            {upcoming.map((exam, idx) => {
              const testId = exam.id ?? exam.testId ?? null;
              const key = testId ?? `${exam.testCode || "no-code"}-${idx}`;
              const blocked = exam.blocked === true;
              const canResume = exam.canResume === true;
              const canEnter = exam.canEnter === true;
              return (
                <tr key={key} className="border-b border-crt-line/40">
                  <td className="px-3 py-2">{exam.testCode}</td>
                  <td className="px-3 py-2">{exam.name}</td>
                  <td className="px-3 py-2">{(exam.subjectCode||exam.subjectCourseCode)} — {exam.subjectName}</td>
                  <td className="px-3 py-2">{(exam.departmentCode||exam.deptCode)} — {(exam.departmentName||exam.deptName)}</td>
                  <td className="px-3 py-2">{exam.date} {exam.time}</td>
                  <td className="px-3 py-2">{exam.durationMinutes} min</td>
                  <td className="px-3 py-2">{exam.status}</td>
                  <td className="px-3 py-2">
                    {blocked ? (
                      <RetroButton disabled title="Already submitted / blocked">Blocked</RetroButton>
                    ) : canResume ? (
                      <RetroButton onClick={()=>nav(`/student/exams/${testId}`)}>Resume</RetroButton>
                    ) : canEnter ? (
                      <RetroButton onClick={()=>nav(`/student/exams/${testId}`)}>Enter</RetroButton>
                    ) : (
                      <RetroButton disabled>Unavailable</RetroButton>
                    )}
                  </td>
                </tr>
              );
            })}
          </DataTable>
        </RetroCard>
      )}
    </PageShell>
  );
}
