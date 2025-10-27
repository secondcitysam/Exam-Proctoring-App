import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import client from "../../api/client";

import { fetchDepartments } from "../../api/departments";
import { fetchSubjects } from "../../api/subjects";
import {
  fetchTests,
  getTestMeta,
  finalizeTest,
  unfinalizeTest,
  validateTest,
} from "../../api/tests";

import {
  fetchQuestions,
  createQuestion,
  updateQuestion,
  deleteQuestion,
  reorderQuestions,
  getProctoring,
  updateProctoring,
} from "../../api/questions";

import { buildQuestionPayload } from "../../utils/questions"; // ✅ ensure this file exists as discussed

// Retro kit
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import DataTable from "../../components/DataTable";
import RetroToggle from "../../components/RetroToggle";
import { RetroButton, RetroInput, RetroSelect, RetroTextArea } from "../../components/RetroInput";

export default function Questions() {
  const navigate = useNavigate();

  // filter chain: dept -> subject -> test
  const [departments, setDepartments] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [tests, setTests] = useState([]);

  const [deptId, setDeptId] = useState("");
  const [subjectId, setSubjectId] = useState("");
  const [testId, setTestId] = useState("");

  // questions
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const hasQuestions = useMemo(() => rows.length > 0, [rows]);
  const totalMarksClient = useMemo(
    () => rows.reduce((s, q) => s + (q.marks || 0), 0),
    [rows]
  );

  // new/edit question form
  const [qForm, setQForm] = useState({
    text: "",
    marks: 1,
    options: ["", ""],
    correctIndex: 0,
  });
  const [editingId, setEditingId] = useState(null);

  // proctoring
  const [proctor, setProctor] = useState({
    faceVerificationEnabled: false,
    faceWarnBeforeAutoSubmit: 0,
    multiFaceEnabled: false,
    multiFaceWarnBeforeAutoSubmit: 0,
    audioAnomalyEnabled: false,
    audioWarnBeforeAutoSubmit: 0,
    objectDetectionEnabled: false,
    objectWarnBeforeAutoSubmit: 0,
    antiTabSwitchEnabled: false,
    fullScreenLockEnabled: false,
    antiTabWarnBeforeAutoSubmit: 0,
    // NEW:
      gazeDetectionEnabled: false,
      gazeWarnBeforeAutoSubmit: 0,
  });

  // meta: publish state + question count (we DO NOT disable editing based on this)
  const [meta, setMeta] = useState({ questionsLocked: false, questionCount: 0 });

  // Persist draft form per test
  useEffect(() => {
    if (!testId) return;
    const key = `qForm:${testId}`;
    const saved = localStorage.getItem(key);
    if (saved) setQForm(JSON.parse(saved));
  }, [testId]);

  useEffect(() => {
    if (!testId) return;
    const key = `qForm:${testId}`;
    localStorage.setItem(key, JSON.stringify(qForm));
  }, [testId, qForm]);

  // gate
  useEffect(() => {
    (async () => {
      try {
        const me = await client.get("/api/auth/me");
        const roles = me.data.roles || [];
        const isAdmin = roles.includes("ROLE_ADMIN");
        if (!isAdmin || !me.data.registrationComplete) {
          navigate("/login", { replace: true });
          return;
        }
      } catch {
        navigate("/login", { replace: true });
        return;
      }
      await loadDeps();
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function loadDeps() {
    setLoading(true);
    try {
      const deps = await fetchDepartments();
      setDepartments(deps);
      if (deps.length) {
        const d = String(deps[0].id);
        setDeptId(d);
        await onDeptChange(d);
      } else {
        setLoading(false);
      }
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load departments");
      setLoading(false);
    }
  }

  async function onDeptChange(val) {
    setDeptId(val);
    try {
      const subs = await fetchSubjects(Number(val));
      setSubjects(subs);
      if (subs.length) {
        const s = String(subs[0].id);
        setSubjectId(s);
        const tlist = await fetchTests(Number(s));
        setTests(tlist);
        if (tlist.length) {
          const t = String(tlist[0].id);
          setTestId(t);
          await loadQuestions(t);
          await loadProctoring(t);
          await loadMeta(t);
        } else {
          setTestId("");
          setRows([]);
          setMeta({ questionsLocked: false, questionCount: 0 });
          setLoading(false);
        }
      } else {
        setSubjectId("");
        setTests([]);
        setTestId("");
        setRows([]);
        setMeta({ questionsLocked: false, questionCount: 0 });
        setLoading(false);
      }
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load subjects/tests");
      setLoading(false);
    }
  }

  async function onSubjectChange(val) {
    setSubjectId(val);
    try {
      const tlist = await fetchTests(Number(val));
      setTests(tlist);
      if (tlist.length) {
        const t = String(tlist[0].id);
        setTestId(t);
        await loadQuestions(t);
        await loadProctoring(t);
        await loadMeta(t);
      } else {
        setTestId("");
        setRows([]);
        setMeta({ questionsLocked: false, questionCount: 0 });
      }
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load tests");
    }
  }

  async function onTestChange(val) {
    setTestId(val);
    await loadQuestions(val);
    await loadProctoring(val);
    await loadMeta(val);
  }

  async function loadQuestions(tid) {
    setLoading(true);
    setError("");
    setInfo("");
    try {
      const list = await fetchQuestions(Number(tid));
      setRows(list);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load questions");
    } finally {
      setLoading(false);
    }
  }

  async function loadProctoring(tid) {
    try {
      const data = await getProctoring(Number(tid));
      setProctor(data);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load proctoring");
    }
  }

  async function loadMeta(tid) {
    try {
      const m = await getTestMeta(Number(tid));
      setMeta(m);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Failed to load test meta");
    }
  }

  // Question form helpers
  const setOption = (idx, val) => {
    setQForm((f) => {
      const opts = f.options.slice();
      opts[idx] = val;
      return { ...f, options: opts };
    });
  };
  const addOption = () => setQForm((f) => ({ ...f, options: [...f.options, ""] }));
  const removeOption = (idx) =>
    setQForm((f) => {
      const opts = f.options.slice();
      opts.splice(idx, 1);
      let ci = f.correctIndex;
      if (ci >= opts.length) ci = Math.max(0, opts.length - 1);
      return { ...f, options: opts, correctIndex: ci };
    });

  // Create
  async function handleCreate(e) {
    e.preventDefault();
    if (!testId) return;
    const optsClean = qForm.options.map((o) => o.trim()).filter((o) => o.length > 0);
    if (optsClean.length < 2) {
      setError("At least 2 options required");
      return;
    }
    setSaving(true);
    setError("");
    setInfo("");
    try {
      const payload = {
        text: qForm.text.trim(),
        marks: Number(qForm.marks || 1),
        options: optsClean,
        correctIndex: Math.min(qForm.correctIndex, optsClean.length - 1),
      };
      const created = await createQuestion(Number(testId), payload);
      setRows((r) => [...r, created]);
      setQForm({ text: "", marks: 1, options: ["", ""], correctIndex: 0 });
      setInfo("Question added.");
      // refresh count in meta
      const m = await getTestMeta(Number(testId));
      setMeta(m);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Create failed");
    } finally {
      setSaving(false);
    }
  }

  // Edit
  function startEdit(row) {
    setEditingId(row.id);
    setQForm({
      text: row.text,
      marks: row.marks,
      options: row.options.slice(),
      correctIndex: row.correctIndex,
    });
    setError("");
    setInfo("");
  }
  function cancelEdit() {
    setEditingId(null);
    setQForm({ text: "", marks: 1, options: ["", ""], correctIndex: 0 });
  }

  // Update
  async function handleUpdate(id) {
    const optsClean = qForm.options.map((o) => o.trim()).filter((o) => o.length > 0);
    if (optsClean.length < 2) {
      setError("At least 2 options required");
      return;
    }
    setSaving(true);
    setError("");
    setInfo("");
    try {
      const payload = {
        text: qForm.text.trim(),
        marks: Number(qForm.marks || 1),
        options: optsClean,
        correctIndex: Math.min(qForm.correctIndex, optsClean.length - 1),
      };
      const updated = await updateQuestion(id, payload);
      setRows((r) => r.map((x) => (x.id === id ? updated : x)));
      cancelEdit();
      setInfo("Question updated.");
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Update failed");
    } finally {
      setSaving(false);
    }
  }

  // Delete
  async function handleDelete(id) {
    if (!confirm("Delete this question?")) return;
    setSaving(true);
    setError("");
    setInfo("");
    try {
      await deleteQuestion(id);
      setRows((r) => r.filter((x) => x.id !== id));
      setInfo("Question deleted.");
      const m = await getTestMeta(Number(testId));
      setMeta(m);
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Delete failed");
    } finally {
      setSaving(false);
    }
  }

  // Reorder (simple up/down)
  async function move(id, delta) {
    const idx = rows.findIndex((x) => x.id === id);
    if (idx < 0) return;
    const newIdx = idx + delta;
    if (newIdx < 0 || newIdx >= rows.length) return;
    const copy = rows.slice();
    const [item] = copy.splice(idx, 1);
    copy.splice(newIdx, 0, item);
    setRows(copy);
    try {
      await reorderQuestions(Number(testId), copy.map((x) => x.id));
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Reorder failed");
    }
  }

  // Proctoring save
  // Proctoring save
  async function saveProctoring() {
    if (!testId) return;
    setSaving(true);
    setError("");
    setInfo("");
    try {
      // --- NEW: sanitize numeric fields to ensure they persist correctly
      const payload = {
        ...proctor,
        faceWarnBeforeAutoSubmit: Number(proctor.faceWarnBeforeAutoSubmit || 0),
        multiFaceWarnBeforeAutoSubmit: Number(proctor.multiFaceWarnBeforeAutoSubmit || 0),
        audioWarnBeforeAutoSubmit: Number(proctor.audioWarnBeforeAutoSubmit || 0),
        objectWarnBeforeAutoSubmit: Number(proctor.objectWarnBeforeAutoSubmit || 0),
        antiTabWarnBeforeAutoSubmit: Number(proctor.antiTabWarnBeforeAutoSubmit || 0),
        gazeWarnBeforeAutoSubmit: Number(proctor.gazeWarnBeforeAutoSubmit || 0),
      };
      const updated = await updateProctoring(Number(testId), payload);
      setProctor(updated);
      setInfo("Proctoring settings updated.");
    } catch (e) {
      const s = e?.response?.data;
      setError(s?.error || s?.message || e?.message || "Save failed");
    } finally {
      setSaving(false);
    }
  }

  return (
    <PageShell title="Manage Questions & Proctoring">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      {info && <div className="mb-3 text-emerald-400">{info}</div>}

      {/* Filters */}
      <RetroCard className="mb-4">
        <div className="grid grid-cols-1 items-end gap-3 md:grid-cols-3">
          <div>
            <label className="mb-1 block text-xs text-white/60">Department</label>
            <RetroSelect value={deptId} onChange={(e) => onDeptChange(e.target.value)}>
              {departments.map((d) => (
                <option key={d.id} value={String(d.id)}>{d.code} — {d.name}</option>
              ))}
            </RetroSelect>
          </div>
          <div>
            <label className="mb-1 block text-xs text-white/60">Subject</label>
            <RetroSelect value={subjectId} onChange={(e) => onSubjectChange(e.target.value)}>
              {subjects.map((s) => (
                <option key={s.id} value={String(s.id)}>{s.courseCode} — {s.name}</option>
              ))}
            </RetroSelect>
          </div>
          <div>
            <label className="mb-1 block text-xs text-white/60">Test</label>
            <RetroSelect value={testId} onChange={(e) => onTestChange(e.target.value)}>
              {tests.map((t) => (
                <option key={t.id} value={String(t.id)}>{t.testCode} — {t.name}</option>
              ))}
            </RetroSelect>
          </div>
        </div>
      </RetroCard>

      {/* Publish bar (info) */}
      <RetroCard className={meta.questionsLocked ? "bg-yellow-900/20" : "bg-emerald-900/20"}>
        <div className="flex flex-col items-start justify-between gap-3 md:flex-row md:items-center">
          <div className="text-white/90">
            <strong>Status:</strong> {meta.questionsLocked ? "Published" : "Draft"}{" "}
            {" • "}<strong>Total Questions:</strong> {meta.questionCount}{" "}
            {" • "}<strong>Total Marks:</strong> {totalMarksClient}
          </div>
          <div className="flex gap-2">
            {!meta.questionsLocked ? (
              <RetroButton
                onClick={async () => {
                  try {
                    const v = await validateTest(Number(testId));
                    if (!v.ok) {
                      const msgs = (v.issues || []).map((it) => `• ${it.message}`).join("\n");
                      alert(
                        `Please fix these issues before submitting:\n\n${msgs}\n\n` +
                        `Summary: totalMarks=${v.totalMarks}, passingMarks=${v.passingMarks}, questions=${v.questionCount}`
                      );
                      return;
                    }
                    if (!confirm(`Submit question set?\n\nQuestions: ${v.questionCount}\nTotal Marks: ${v.totalMarks}\nPassing Marks: ${v.passingMarks}\n\nYou can still edit later.`)) return;
                    const m = await finalizeTest(Number(testId));
                    setMeta(m); setInfo("Question set published."); setError("");
                  } catch (e) {
                    const s = e?.response?.data;
                    setError(s?.error || s?.message || e?.message || "Finalize failed");
                  }
                }}
                disabled={!testId || saving || rows.length === 0}
                title={rows.length === 0 ? "Add at least one question first" : ""}
              >
                Submit Question Set
              </RetroButton>
            ) : (
              <RetroButton
                onClick={async () => {
                  try {
                    if (!confirm("Mark as draft again? (You can continue editing regardless.)")) return;
                    const m = await unfinalizeTest(Number(testId));
                    setMeta(m); setInfo("Question set marked as draft."); setError("");
                  } catch (e) {
                    const s = e?.response?.data;
                    setError(s?.error || s?.message || e?.message || "Unfinalize failed");
                  }
                }}
                disabled={!testId || saving}
              >
                Unfinalize
              </RetroButton>
            )}
          </div>
        </div>
      </RetroCard>

      {/* Proctoring settings */}
      <RetroCard className="mb-4">
        <h3 className="mb-3 font-mono text-white">Proctoring Settings</h3>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <div className="space-y-2">
            <RetroToggle
              label="Face Verification"
              checked={proctor.faceVerificationEnabled}
              onChange={(v)=> setProctor(p=> ({...p, faceVerificationEnabled: v}))}
              helper="Verify same person at intervals"
            />
            <label className="text-xs text-white/60">Warnings before auto submit</label>
            <RetroInput
              type="number" min={0}
              value={proctor.faceWarnBeforeAutoSubmit ?? 0}
              onChange={(e)=> setProctor(p=> ({...p, faceWarnBeforeAutoSubmit: Number(e.target.value || 0)}))}
              className="w-40"
            />
          </div>

          <div className="space-y-2">
            <RetroToggle
              label="Multiple Face Detection"
              checked={proctor.multiFaceEnabled}
              onChange={(v)=> setProctor(p=> ({...p, multiFaceEnabled: v}))}
            />
            <label className="text-xs text-white/60">Warnings before auto submit</label>
            <RetroInput
              type="number" min={0}
              value={proctor.multiFaceWarnBeforeAutoSubmit ?? 0}
              onChange={(e)=> setProctor(p=> ({...p, multiFaceWarnBeforeAutoSubmit: Number(e.target.value || 0)}))}
              className="w-40"
            />
          </div>

          <div className="space-y-2">
            <RetroToggle
              label="Audio Anomaly (Background Noise)"
              checked={proctor.audioAnomalyEnabled}
              onChange={(v)=> setProctor(p=> ({...p, audioAnomalyEnabled: v}))}
            />
            <label className="text-xs text-white/60">Warnings before auto submit</label>
            <RetroInput
              type="number" min={0}
              value={proctor.audioWarnBeforeAutoSubmit ?? 0}
              onChange={(e)=> setProctor(p=> ({...p, audioWarnBeforeAutoSubmit: Number(e.target.value || 0)}))}
              className="w-40"
            />
          </div>


          <div className="space-y-2">
            <RetroToggle
              label="Gaze / Eyes-away"
              checked={proctor.gazeDetectionEnabled}
              onChange={(v)=> setProctor(p=> ({...p, gazeDetectionEnabled: v}))}
              helper="Warn when the student looks far away from screen"
            />
            <label className="text-xs text-white/60">Warnings before auto submit</label>
            <RetroInput
              type="number" min={0}
              value={proctor.gazeWarnBeforeAutoSubmit ?? 0}
              onChange={(e)=> setProctor(p=> ({...p, gazeWarnBeforeAutoSubmit: Number(e.target.value || 0)}))}
              className="w-40"
            />
          </div>


          <div className="space-y-2">
            <RetroToggle
              label="Object Detection"
              checked={proctor.objectDetectionEnabled}
              onChange={(v)=> setProctor(p=> ({...p, objectDetectionEnabled: v}))}
            />
            <label className="text-xs text-white/60">Warnings before auto submit</label>
            <RetroInput
              type="number" min={0}
              value={proctor.objectWarnBeforeAutoSubmit ?? 0}
              onChange={(e)=> setProctor(p=> ({...p, objectWarnBeforeAutoSubmit: Number(e.target.value || 0)}))}
              className="w-40"
            />
          </div>

          <div className="space-y-2">
            <RetroToggle
              label="Anti Tab Switch"
              checked={proctor.antiTabSwitchEnabled}
              onChange={(v)=> setProctor(p=> ({...p, antiTabSwitchEnabled: v}))}
              extra={
                <label className="mt-3 block text-sm text-white/80">
                  <input
                    type="checkbox"
                    className="mr-2 h-4 w-4 accent-phosphor"
                    checked={proctor.fullScreenLockEnabled}
                    onChange={(e)=> setProctor(p=> ({...p, fullScreenLockEnabled: e.target.checked}))}
                  />
                  Full Screen Lock
                </label>
              }
            />
            <label className="text-xs text-white/60">Warnings before auto submit</label>
            <RetroInput
              type="number" min={0}
              value={proctor.antiTabWarnBeforeAutoSubmit ?? 0}
              onChange={(e)=> setProctor(p=> ({...p, antiTabWarnBeforeAutoSubmit: Number(e.target.value || 0)}))}
              className="w-40"
            />
          </div>
        </div>

        <RetroButton onClick={saveProctoring} disabled={!testId || saving} className="mt-4">
          {saving ? "Saving…" : "Save Proctoring"}
        </RetroButton>
      </RetroCard>

      {/* Create / Edit question */}
      <RetroCard className="mb-4">
        <h3 className="mb-3 font-mono text-white">{editingId ? "Edit Question" : "Add Question"}</h3>
        <form onSubmit={handleCreate} className="grid gap-3">
          <RetroTextArea
            placeholder="Question text"
            value={qForm.text}
            onChange={(e)=> setQForm((f)=> ({...f, text: e.target.value}))}
            rows={3}
            required
          />
          <div className="flex items-center gap-3">
            <label className="text-white/80">Marks:</label>
            <RetroInput
              type="number" min={1}
              value={qForm.marks}
              onChange={(e)=> setQForm((f)=> ({...f, marks: Number(e.target.value || 1)}))}
              required
              className="w-28"
            />
          </div>

          <div>
            <strong className="font-mono text-white">Options</strong>
            {qForm.options.map((opt, i) => (
              <div key={i} className="mt-2 flex items-center gap-3">
                <RetroInput
                  placeholder={`Option ${i + 1}`}
                  value={opt}
                  onChange={(e)=> setOption(i, e.target.value)}
                  required
                  className="flex-1"
                />
                <label className="text-white/80">
                  <input
                    type="radio"
                    name="correct"
                    className="mr-2 h-4 w-4 accent-phosphor"
                    checked={qForm.correctIndex === i}
                    onChange={()=> setQForm((f)=> ({...f, correctIndex: i}))}
                  />
                  Correct
                </label>
                {qForm.options.length > 2 && (
                  <RetroButton type="button" onClick={()=> removeOption(i)}>–</RetroButton>
                )}
              </div>
            ))}
            <RetroButton type="button" onClick={addOption} className="mt-3">+ Add Option</RetroButton>
          </div>

          <div className="mt-1">
            {editingId ? (
              <div className="flex gap-2">
                <RetroButton type="button" onClick={()=> handleUpdate(editingId)} disabled={saving}>
                  {saving ? "Saving…" : "Save"}
                </RetroButton>
                <RetroButton type="button" onClick={cancelEdit} disabled={saving}>Cancel</RetroButton>
              </div>
            ) : (
              <RetroButton type="submit" disabled={saving || !testId}>
                {saving ? "Saving…" : "Add Question"}
              </RetroButton>
            )}
          </div>
        </form>
      </RetroCard>

      {/* Questions table */}
      {loading ? (
        <div className="text-white/80">Loading…</div>
      ) : !hasQuestions ? (
        <RetroCard>No questions yet. Add your first one above.</RetroCard>
      ) : (
        <RetroCard>
          <DataTable headers={["#","Question","Marks","Correct Option","Reorder","Actions"]} minWidth={960}>
            {rows.map((r, idx) => (
              <tr key={r.id} className="border-b border-crt-line/40 align-top">
                <td className="px-3 py-2">{idx + 1}</td>
                <td className="px-3 py-2">
                  <div className="whitespace-pre-wrap">{r.text}</div>
                  <ul className="ml-4 mt-2 list-outside">
                    {r.options.map((o, i) => (
                      <li key={i} className={i === r.correctIndex ? "list-disc" : "list-[circle]"}>
                        {o} {i === r.correctIndex ? <strong>(correct)</strong> : null}
                      </li>
                    ))}
                  </ul>
                </td>
                <td className="px-3 py-2">{r.marks}</td>
                <td className="px-3 py-2">{r.options[r.correctIndex] ?? <em>index {r.correctIndex}</em>}</td>
                <td className="px-3 py-2">
                  <div className="flex gap-2">
                    <RetroButton onClick={()=> move(r.id, -1)} disabled={idx === 0 || saving}>↑ Up</RetroButton>
                    <RetroButton onClick={()=> move(r.id, +1)} disabled={idx === rows.length - 1 || saving}>↓ Down</RetroButton>
                  </div>
                </td>
                <td className="px-3 py-2">
                  <div className="flex gap-2">
                    <RetroButton onClick={()=> startEdit(r)} disabled={saving}>Edit</RetroButton>
                    <RetroButton onClick={()=> handleDelete(r.id)} disabled={saving}>Delete</RetroButton>
                  </div>
                </td>
              </tr>
            ))}
          </DataTable>
        </RetroCard>
      )}
    </PageShell>
  );
}
