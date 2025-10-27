// src/pages/admin/Tests.jsx
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import client from "../../api/client";
import { fetchDepartments } from "../../api/departments";
import { fetchSubjects } from "../../api/subjects";
import { fetchTests, createTest, updateTest, deleteTest } from "../../api/tests";
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import DataTable from "../../components/DataTable";
import { RetroButton, RetroInput, RetroSelect } from "../../components/RetroInput";

export default function Tests() {
  const navigate = useNavigate();

  const [departments, setDepartments] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [selectedDeptId, setSelectedDeptId] = useState("");
  const [selectedSubjectId, setSelectedSubjectId] = useState("");

  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");

  const [form, setForm] = useState({
    subjectId: "",
    testCode: "",
    name: "",
    startTime: "",
    durationMinutes: "",
    passingMarks: "",
  });
  const [editingId, setEditingId] = useState(null);

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data.roles || [];
        const isAdmin = roles.includes("ROLE_ADMIN");
        if (!isAdmin || !data.registrationComplete) { navigate("/login", { replace: true }); return; }
      } catch { navigate("/login", { replace: true }); return; }
      await loadDeps();
    })();
  }, [navigate]);

  async function loadDeps() {
    try {
      const deps = await fetchDepartments();
      setDepartments(deps);
      if (deps.length > 0) {
        const firstDeptId = String(deps[0].id);
        setSelectedDeptId(firstDeptId);
        await loadSubjects(firstDeptId);
      } else {
        setLoading(false);
      }
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load departments");
      setLoading(false);
    }
  }

  async function loadSubjects(deptId, selectFirst = true) {
    try {
      const list = await fetchSubjects(Number(deptId));
      setSubjects(list);
      let subjId = "";
      if (selectFirst && list.length > 0) {
        subjId = String(list[0].id);
      }
      setSelectedSubjectId(subjId);
      setForm((f) => ({ ...f, subjectId: subjId || "" }));
      await loadTests(subjId);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load subjects");
      setSubjects([]); setSelectedSubjectId(""); setForm((f) => ({ ...f, subjectId: "" }));
      setRows([]); setLoading(false);
    }
  }

  async function loadTests(subjectId) {
    setLoading(true); setError(""); setInfo("");
    try {
      const list = await fetchTests(subjectId ? Number(subjectId) : undefined);
      setRows(list);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load tests");
    } finally { setLoading(false); }
  }

  const onDeptFilterChange = async (e) => {
    const val = e.target.value;
    setSelectedDeptId(val);
    await loadSubjects(val);
  };

  const onSubjectFilterChange = async (e) => {
    const val = e.target.value;
    setSelectedSubjectId(val);
    setForm((f) => ({ ...f, subjectId: val || "" }));
    await loadTests(val);
  };

  const onChange = (e) => {
    const { name, value } = e.target;
    setForm((f) => ({ ...f, [name]: value }));
    if (name === "subjectId") {
      setSelectedSubjectId(value);
      loadTests(value);
    }
  };

  const toInt = (v) => (v === "" ? "" : Number(v));

  async function handleCreate(e) {
    e.preventDefault();
    if (!form.subjectId || !form.testCode.trim() || !form.name.trim() || !form.startTime ||
        !form.durationMinutes || form.durationMinutes <= 0 || form.passingMarks === "" || form.passingMarks < 0) return;

    setSaving(true); setError(""); setInfo("");
    try {
      const payload = {
        subjectId: Number(form.subjectId),
        testCode: form.testCode.trim(),
        name: form.name.trim(),
        startTime: form.startTime,
        durationMinutes: Number(form.durationMinutes),
        passingMarks: Number(form.passingMarks),
      };
      const created = await createTest(payload);
      if (!selectedSubjectId || String(created.subjectId) === String(selectedSubjectId)) {
        setRows((r) => [created, ...r]);
      }
      setForm({ subjectId: selectedSubjectId || "", testCode: "", name: "", startTime: "", durationMinutes: "", passingMarks: "" });
      setInfo("Test added.");
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Create failed");
    } finally { setSaving(false); }
  }

  function startEdit(row) {
    setEditingId(row.id);
    setForm({
      subjectId: String(row.subjectId),
      testCode: row.testCode,
      name: row.name,
      startTime: row.startTime ? row.startTime : "",
      durationMinutes: String(row.durationMinutes ?? ""),
      passingMarks: String(row.passingMarks ?? ""),
    });
    setInfo(""); setError("");
  }

  function cancelEdit() {
    setEditingId(null);
    setForm({ subjectId: selectedSubjectId || "", testCode: "", name: "", startTime: "", durationMinutes: "", passingMarks: "" });
  }

  async function handleUpdate(id) {
    if (!form.name.trim() || !form.startTime || !form.durationMinutes || form.passingMarks === "") return;
    setSaving(true); setError(""); setInfo("");
    try {
      const payload = {
        name: form.name.trim(),
        startTime: form.startTime,
        durationMinutes: Number(form.durationMinutes),
        passingMarks: Number(form.passingMarks),
      };
      const updated = await updateTest(id, payload);
      setRows((r) => r.map((x) => (x.id === id ? updated : x)));
      cancelEdit();
      setInfo("Test updated.");
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Update failed");
    } finally { setSaving(false); }
  }

  async function handleDelete(id) {
    if (!confirm("Delete this test?")) return;
    setSaving(true); setError(""); setInfo("");
    try {
      await deleteTest(id);
      setRows((r) => r.filter((x) => x.id !== id));
      setInfo("Test deleted.");
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Delete failed");
    } finally { setSaving(false); }
  }

  const hasData = useMemo(() => rows.length > 0, [rows]);

  return (
    <PageShell title="Manage Tests">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      {info && <div className="mb-3 text-emerald-400">{info}</div>}

      <div className="mb-4 grid grid-cols-[260px_260px_1fr] items-end gap-3">
        <div>
          <label className="text-xs text-white/60">Department</label>
          <RetroSelect value={selectedDeptId} onChange={onDeptFilterChange}>
            {departments.length === 0 && <option value="">No Departments</option>}
            {departments.map((d) => (
              <option key={d.id} value={String(d.id)}>{d.code} — {d.name}</option>
            ))}
          </RetroSelect>
        </div>
        <div>
          <label className="text-xs text-white/60">Subject</label>
          <RetroSelect value={selectedSubjectId} onChange={onSubjectFilterChange}>
            <option value="">All Subjects</option>
            {subjects.map((s) => (
              <option key={s.id} value={String(s.id)}>{s.courseCode} — {s.name}</option>
            ))}
          </RetroSelect>
        </div>
      </div>

      <RetroCard className="mb-4">
        <form
          onSubmit={handleCreate}
          className="grid grid-cols-[260px_160px_1fr_240px_140px_140px_120px] items-center gap-3"
        >
          <RetroSelect name="subjectId" value={form.subjectId || selectedSubjectId || ""} onChange={onChange} disabled={saving || editingId !== null} required>
            <option value="">Select Subject</option>
            {subjects.map((s) => (
              <option key={s.id} value={String(s.id)}>{s.courseCode} — {s.name}</option>
            ))}
          </RetroSelect>

          <RetroInput name="testCode" placeholder="Test Code" value={form.testCode} onChange={onChange} disabled={saving || editingId !== null} required />
          <RetroInput name="name" placeholder="Test Name" value={form.name} onChange={onChange} disabled={saving || editingId !== null} required />

          <RetroInput type="datetime-local" name="startTime" value={form.startTime} onChange={onChange} disabled={saving || editingId !== null} required />
          <RetroInput type="number" name="durationMinutes" placeholder="Duration (min)" value={form.durationMinutes} onChange={(e)=>setForm((f)=>({...f, durationMinutes: toInt(e.target.value)}))} min={1} disabled={saving || editingId !== null} required />
          <RetroInput type="number" name="passingMarks" placeholder="Passing" value={form.passingMarks} onChange={(e)=>setForm((f)=>({...f, passingMarks: toInt(e.target.value)}))} min={0} disabled={saving || editingId !== null} required />

          <RetroButton type="submit" disabled={saving || editingId !== null}>
            {saving && editingId === null ? "Saving..." : "Add"}
          </RetroButton>
        </form>
      </RetroCard>

      {loading ? (
        <div className="text-white/80">Loading…</div>
      ) : !hasData ? (
        <RetroCard>No tests yet. Add your first one above.</RetroCard>
      ) : (
        <RetroCard>
          <DataTable headers={["ID","Subject","Test Code","Name","Start","Duration","Passing","Actions"]} minWidth={960}>
            {rows.map((r) => {
              const subj = subjects.find((s) => String(s.id) === String(r.subjectId));
              const label = subj ? `${subj.courseCode} — ${subj.name}` : `#${r.subjectId}`;
              return (
                <tr key={r.id} className="border-b border-crt-line/40">
                  <td className="px-3 py-2">{r.id}</td>
                  <td className="px-3 py-2">{label}</td>
                  <td className="px-3 py-2">{r.testCode}</td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <RetroInput name="name" value={form.name} onChange={onChange} required />
                    ) : (r.name)}
                  </td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <RetroInput type="datetime-local" name="startTime" value={form.startTime} onChange={(e)=>setForm((f)=>({...f, startTime: e.target.value }))} required />
                    ) : (new Date(r.startTime).toLocaleString())}
                  </td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <RetroInput type="number" name="durationMinutes" value={form.durationMinutes} onChange={(e)=>setForm((f)=>({...f, durationMinutes: toInt(e.target.value)}))} min={1} required />
                    ) : (`${r.durationMinutes} min`)}
                  </td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <RetroInput type="number" name="passingMarks" value={form.passingMarks} onChange={(e)=>setForm((f)=>({...f, passingMarks: toInt(e.target.value)}))} min={0} required />
                    ) : (r.passingMarks)}
                  </td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <div className="flex gap-2">
                        <RetroButton onClick={() => handleUpdate(r.id)} disabled={saving}>{saving ? "Saving..." : "Save"}</RetroButton>
                        <RetroButton onClick={cancelEdit} disabled={saving}>Cancel</RetroButton>
                      </div>
                    ) : (
                      <div className="flex gap-2">
                        <RetroButton onClick={() => startEdit(r)} disabled={saving}>Edit</RetroButton>
                        <RetroButton onClick={() => handleDelete(r.id)} disabled={saving}>Delete</RetroButton>
                      </div>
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
