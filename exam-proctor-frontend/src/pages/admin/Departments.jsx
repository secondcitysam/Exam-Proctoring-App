// src/pages/admin/Departments.jsx
import { useEffect, useMemo, useState } from "react";
import { fetchDepartments, createDepartment, updateDepartment, deleteDepartment } from "../../api/departments";
import client from "../../api/client";
import { useNavigate } from "react-router-dom";
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import DataTable from "../../components/DataTable";
import { RetroButton, RetroInput } from "../../components/RetroInput";

export default function Departments() {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [form, setForm] = useState({ code: "", name: "" });
  const [editingId, setEditingId] = useState(null);
  const navigate = useNavigate();

  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data.roles || [];
        const isAdmin = roles.includes("ROLE_ADMIN");
        if (!isAdmin || !data.registrationComplete) { navigate("/login", { replace:true }); return; }
      } catch { navigate("/login",{replace:true}); return; }
      await load();
    })();
  }, [navigate]);

  async function load() {
    setLoading(true); setError(""); setInfo("");
    try { setRows(await fetchDepartments()); }
    catch(e){ setError(e?.response?.data?.error || "Failed to load departments"); }
    finally { setLoading(false); }
  }
  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  async function handleCreate(e){ e.preventDefault();
    if(!form.code.trim()||!form.name.trim()) return;
    setSaving(true); setError(""); setInfo("");
    try {
      const created = await createDepartment({ code: form.code.trim(), name: form.name.trim() });
      setRows(r=>[created,...r]); setForm({code:"", name:""}); setInfo("Department added.");
    } catch(e){ setError(e?.response?.data?.error || "Create failed"); } finally { setSaving(false); }
  }
  function startEdit(row){ setEditingId(row.id); setForm({ code:row.code, name:row.name }); setInfo(""); setError(""); }
  function cancelEdit(){ setEditingId(null); setForm({ code:"", name:"" }); }

  async function handleUpdate(id){
    if(!form.code.trim()||!form.name.trim()) return;
    setSaving(true); setError(""); setInfo("");
    try{
      const updated = await updateDepartment(id,{ code:form.code.trim(), name:form.name.trim() });
      setRows(r=>r.map(x=>x.id===id?updated:x)); cancelEdit(); setInfo("Department updated.");
    }catch(e){ setError(e?.response?.data?.error || "Update failed"); } finally{ setSaving(false); }
  }
  async function handleDelete(id){
    if(!confirm("Delete this department?")) return;
    setSaving(true); setError(""); setInfo("");
    try{ await deleteDepartment(id); setRows(r=>r.filter(x=>x.id!==id)); setInfo("Department deleted."); }
    catch(e){ setError(e?.response?.data?.error || "Delete failed"); } finally{ setSaving(false); }
  }

  const hasData = useMemo(()=>rows.length>0,[rows]);

  return (
    <PageShell title="Manage Departments">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      {info && <div className="mb-3 text-emerald-400">{info}</div>}

      <RetroCard className="mb-4">
        <form onSubmit={handleCreate} className="grid grid-cols-[200px_1fr_120px] items-center gap-3">
          <RetroInput name="code" placeholder="Dept Code" value={form.code} onChange={onChange} disabled={saving||editingId!==null} required />
          <RetroInput name="name" placeholder="Dept Name" value={form.name} onChange={onChange} disabled={saving||editingId!==null} required />
          <RetroButton type="submit" disabled={saving||editingId!==null}>{saving && editingId===null ? "Saving…" : "Add"}</RetroButton>
        </form>
      </RetroCard>

      {loading ? (
        <div className="text-white/80">Loading…</div>
      ) : !hasData ? (
        <RetroCard>No departments yet. Add your first one above.</RetroCard>
      ) : (
        <RetroCard>
          <DataTable headers={["ID","Code","Name","Actions"]} minWidth={640}>
            {rows.map((r)=>(
              <tr key={r.id} className="border-b border-crt-line/40">
                <td className="px-3 py-2">{r.id}</td>
                <td className="px-3 py-2">
                  {editingId===r.id ? <RetroInput name="code" value={form.code} onChange={onChange} required /> : r.code}
                </td>
                <td className="px-3 py-2">
                  {editingId===r.id ? <RetroInput name="name" value={form.name} onChange={onChange} required /> : r.name}
                </td>
                <td className="px-3 py-2">
                  {editingId===r.id ? (
                    <div className="flex gap-2">
                      <RetroButton onClick={()=>handleUpdate(r.id)} disabled={saving}>{saving?"Saving…":"Save"}</RetroButton>
                      <RetroButton className="px-3" onClick={cancelEdit} disabled={saving}>Cancel</RetroButton>
                    </div>
                  ) : (
                    <div className="flex gap-2">
                      <RetroButton onClick={()=>startEdit(r)} disabled={saving}>Edit</RetroButton>
                      <RetroButton onClick={()=>handleDelete(r.id)} disabled={saving}>Delete</RetroButton>
                    </div>
                  )}
                </td>
              </tr>
            ))}
          </DataTable>
        </RetroCard>
      )}
    </PageShell>
  );
}
