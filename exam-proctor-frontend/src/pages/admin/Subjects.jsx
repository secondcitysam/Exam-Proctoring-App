// src/pages/admin/Subjects.jsx
import { useEffect, useMemo, useState } from "react";
import { fetchDepartments } from "../../api/departments";
import { fetchSubjects, createSubject, updateSubject, deleteSubject } from "../../api/subjects";
import client from "../../api/client";
import { useNavigate } from "react-router-dom";
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import DataTable from "../../components/DataTable";
import { RetroButton, RetroInput, RetroSelect } from "../../components/RetroInput";

export default function Subjects() {
  const [departments, setDepartments] = useState([]);
  const [selectedDeptId, setSelectedDeptId] = useState("");
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");

  const [form, setForm] = useState({ departmentId: "", courseCode: "", name: "" });
  const [editingId, setEditingId] = useState(null);
  const navigate = useNavigate();

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data.roles || [];
        const isAdmin = roles.includes("ROLE_ADMIN");
        if (!isAdmin || !data.registrationComplete) { navigate("/login", { replace: true }); return; }
      } catch { navigate("/login", { replace: true }); return; }
      await loadDeps();
      await loadRows();
    })();
  }, [navigate]);

  async function loadDeps() {
    try {
      const deps = await fetchDepartments();
      setDepartments(deps);
      if (deps.length === 1) {
        setSelectedDeptId(String(deps[0].id));
        setForm((f) => ({ ...f, departmentId: String(deps[0].id) }));
      }
    } catch (e) {
      const server = e?.response?.data;
      setError(server?.error || server?.message || e?.message || "Failed to load departments");
    }
  }

  async function loadRows(deptId = selectedDeptId) {
    setLoading(true); setError(""); setInfo("");
    try {
      const list = await fetchSubjects(deptId ? Number(deptId) : undefined);
      setRows(list);
    } catch (e) {
      const server = e?.response?.data;
      setError(server?.error || server?.message || e?.message || "Failed to load subjects");
    } finally { setLoading(false); }
  }

  const onDeptFilterChange = async (e) => {
    const val = e.target.value;
    setSelectedDeptId(val);
    setForm((f) => ({ ...f, departmentId: val || "" }));
    await loadRows(val);
  };

  const onChange = (e) => {
    const { name, value } = e.target;
    setForm((f) => ({ ...f, [name]: value }));
    if (name === "departmentId") { setSelectedDeptId(value); loadRows(value); }
  };

  async function handleCreate(e) {
    e.preventDefault();
    if (!form.departmentId || !form.courseCode.trim() || !form.name.trim()) return;
    setSaving(true); setError(""); setInfo("");
    try {
      const created = await createSubject({
        departmentId: Number(form.departmentId),
        courseCode: form.courseCode.trim(),
        name: form.name.trim(),
      });
      if (!selectedDeptId || String(created.departmentId) === String(selectedDeptId)) {
        setRows((r) => [created, ...r]);
      }
      setForm({ departmentId: selectedDeptId || "", courseCode: "", name: "" });
      setInfo("Subject added.");
    } catch (e) {
      const server = e?.response?.data;
      setError(server?.error || server?.message || e?.message || "Create failed");
    } finally { setSaving(false); }
  }

  function startEdit(row) {
    setEditingId(row.id);
    setForm({ departmentId: String(row.departmentId), courseCode: row.courseCode, name: row.name });
    setInfo(""); setError("");
  }
  function cancelEdit() {
    setEditingId(null);
    setForm({ departmentId: selectedDeptId || "", courseCode: "", name: "" });
  }

  async function handleUpdate(id) {
    if (!form.courseCode.trim() || !form.name.trim()) return;
    setSaving(true); setError(""); setInfo("");
    try {
      const updated = await updateSubject(id, { courseCode: form.courseCode.trim(), name: form.name.trim() });
      setRows((r) => r.map((x) => (x.id === id ? updated : x)));
      cancelEdit();
      setInfo("Subject updated.");
    } catch (e) {
      const server = e?.response?.data;
      setError(server?.error || server?.message || e?.message || "Update failed");
    } finally { setSaving(false); }
  }

  async function handleDelete(id) {
    if (!confirm("Delete this subject?")) return;
    setSaving(true); setError(""); setInfo("");
    try {
      await deleteSubject(id);
      setRows((r) => r.filter((x) => x.id !== id));
      setInfo("Subject deleted.");
    } catch (e) {
      const server = e?.response?.data;
      setError(server?.error || server?.message || e?.message || "Delete failed");
    } finally { setSaving(false); }
  }

  const hasData = useMemo(() => rows.length > 0, [rows]);

  return (
    <PageShell title="Manage Subjects">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      {info && <div className="mb-3 text-emerald-400">{info}</div>}

      <div className="mb-4 grid grid-cols-[260px_1fr] items-center gap-3">
        <div>
          <label className="text-xs text-white/60">Filter by Department</label>
          <RetroSelect value={selectedDeptId} onChange={onDeptFilterChange}>
            <option value="">All Departments</option>
            {departments.map((d) => (
              <option key={d.id} value={String(d.id)}>
                {d.code} — {d.name}
              </option>
            ))}
          </RetroSelect>
        </div>
      </div>

      <RetroCard className="mb-4">
        <form
          onSubmit={handleCreate}
          className="grid grid-cols-[260px_200px_1fr_120px] items-center gap-3"
        >
          <RetroSelect
            name="departmentId"
            value={form.departmentId || selectedDeptId || ""}
            onChange={onChange}
            disabled={saving || editingId !== null}
            required
          >
            <option value="">Select Department</option>
            {departments.map((d) => (
              <option key={d.id} value={String(d.id)}>
                {d.code} — {d.name}
              </option>
            ))}
          </RetroSelect>

          <RetroInput
            name="courseCode"
            placeholder="Course Code"
            value={form.courseCode}
            onChange={onChange}
            disabled={saving || editingId !== null}
            required
          />
          <RetroInput
            name="name"
            placeholder="Subject Name"
            value={form.name}
            onChange={onChange}
            disabled={saving || editingId !== null}
            required
          />
          <RetroButton type="submit" disabled={saving || editingId !== null}>
            {saving && editingId === null ? "Saving..." : "Add"}
          </RetroButton>
        </form>
      </RetroCard>

      {loading ? (
        <div className="text-white/80">Loading…</div>
      ) : !hasData ? (
        <RetroCard>No subjects yet. Add your first one above.</RetroCard>
      ) : (
        <RetroCard>
          <DataTable headers={["ID","Department","Course Code","Subject Name","Actions"]} minWidth={720}>
            {rows.map((r) => {
              const dept = departments.find((d) => String(d.id) === String(r.departmentId));
              const deptLabel = dept ? `${dept.code} — ${dept.name}` : `#${r.departmentId}`;
              return (
                <tr key={r.id} className="border-b border-crt-line/40">
                  <td className="px-3 py-2">{r.id}</td>
                  <td className="px-3 py-2">{deptLabel}</td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <RetroInput name="courseCode" value={form.courseCode} onChange={onChange} required />
                    ) : (r.courseCode)}
                  </td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <RetroInput name="name" value={form.name} onChange={onChange} required />
                    ) : (r.name)}
                  </td>
                  <td className="px-3 py-2">
                    {editingId === r.id ? (
                      <div className="flex gap-2">
                        <RetroButton onClick={() => handleUpdate(r.id)} disabled={saving}>
                          {saving ? "Saving..." : "Save"}
                        </RetroButton>
                        <RetroButton onClick={cancelEdit} disabled={saving}>
                          Cancel
                        </RetroButton>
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
