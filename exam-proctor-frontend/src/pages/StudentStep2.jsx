import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import client from "../api/client";
import { fetchColleges, fetchDepartmentsByCollege } from "../api/publicOrg";
import { uploadFile } from "../api/files";
import { studentStep2 } from "../api/auth";

// Retro kit
import PageShell from "../components/PageShell";
import RetroCard from "../components/RetroCard";
import { RetroButton, RetroInput, RetroSelect } from "../components/RetroInput";

export default function StudentStep2() {
  const navigate = useNavigate();

  const [colleges, setColleges] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [form, setForm] = useState({
    collegeId: "",
    departmentId: "",
    enrollmentNo: "",
    className: "",
    divisionName: "",
    profilePicFile: null,
    profilePicUrl: "",
  });

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");

  // Gate: must be STUDENT and not finished
  useEffect(() => {
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data.roles || [];
        const isStudent = roles.includes("ROLE_STUDENT");
        if (!isStudent) { navigate("/login", { replace: true }); return; }
        if (data.registrationComplete) { navigate("/student/home", { replace: true }); return; }
      } catch {
        navigate("/login", { replace: true }); return;
      }
      await loadColleges();
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function loadColleges() {
    setLoading(true);
    setError("");
    try {
      const list = await fetchColleges();
      setColleges(list);
      if (list.length > 0) {
        const first = String(list[0].id);
        setForm((f) => ({ ...f, collegeId: first }));
        await onCollegeChange(first, true);
      }
    } catch (e) {
      setError(e?.response?.data?.error || "Failed to load colleges");
    } finally {
      setLoading(false);
    }
  }

  async function onCollegeChange(val, initial = false) {
    setForm((f) => ({ ...f, collegeId: val, departmentId: "" }));
    setDepartments([]);
    try {
      const deps = await fetchDepartmentsByCollege(Number(val));
      setDepartments(deps);
      if (deps.length > 0) {
        setForm((f) => ({ ...f, departmentId: String(deps[0].id) }));
      }
      if (!initial) setInfo("");
    } catch (e) {
      setError(e?.response?.data?.error || "Failed to load departments");
    }
  }

  function onChange(e) {
    const { name, value } = e.target;
    setForm((f) => ({ ...f, [name]: value }));
  }

  function onFileChange(e) {
    const file = e.target.files?.[0] || null;
    setForm((f) => ({ ...f, profilePicFile: file }));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setSaving(true);
    setError("");
    setInfo("");

    try {
      let profilePicUrl = form.profilePicUrl;
      if (form.profilePicFile) {
        const { url } = await uploadFile(form.profilePicFile);
        profilePicUrl = url;
      }
      if (!profilePicUrl) {
        setSaving(false);
        setError("Please upload a profile picture.");
        return;
      }

      await studentStep2({
        collegeId: Number(form.collegeId),
        departmentId: Number(form.departmentId),
        enrollmentNo: form.enrollmentNo.trim(),
        className: form.className.trim(),
        divisionName: form.divisionName.trim(),
        profilePicUrl,
      });

      setInfo("Profile completed!");
      navigate("/student/home", { replace: true });
    } catch (e) {
      setError(e?.response?.data?.error || "Failed to complete profile");
    } finally {
      setSaving(false);
    }
  }

  if (loading) return <div className="p-6 text-white/80">Loading…</div>;

  const previewUrl = form.profilePicFile
    ? URL.createObjectURL(form.profilePicFile)
    : form.profilePicUrl || "";

  return (
    <PageShell title="Student — Step 2: Profile">
      {error && <div className="mb-3 text-red-400">{error}</div>}
      {info && <div className="mb-3 text-emerald-400">{info}</div>}

      <RetroCard className="max-w-3xl">
        <form onSubmit={handleSubmit} className="grid gap-4 md:grid-cols-2">
          {/* Profile picture */}
          <div className="md:col-span-2">
            <label className="mb-2 block text-white">Profile Picture</label>
            <input type="file" accept="image/*" onChange={onFileChange} className="text-white/80" />
            {previewUrl && (
              <div className="mt-2">
                <img
                  src={previewUrl}
                  alt="preview"
                  className="h-30 w-30 rounded-lg border border-crt-line object-cover"
                  style={{ width: 120, height: 120 }}
                />
              </div>
            )}
          </div>

          {/* College */}
          <div>
            <label className="mb-2 block text-white">College</label>
            <RetroSelect
              name="collegeId"
              value={form.collegeId}
              onChange={(e) => onCollegeChange(e.target.value)}
              required
            >
              {colleges.map((c) => (
                <option key={c.id} value={String(c.id)}>{c.name}</option>
              ))}
            </RetroSelect>
          </div>

          {/* Department */}
          <div>
            <label className="mb-2 block text-white">Department</label>
            <RetroSelect name="departmentId" value={form.departmentId} onChange={onChange} required>
              {departments.map((d) => (
                <option key={d.id} value={String(d.id)}>{d.code} — {d.name}</option>
              ))}
            </RetroSelect>
          </div>

          {/* Class */}
          <div>
            <label className="mb-2 block text-white">Class</label>
            <RetroInput
              name="className"
              placeholder="e.g., TY"
              value={form.className}
              onChange={onChange}
              required
            />
          </div>

          {/* Division */}
          <div>
            <label className="mb-2 block text-white">Division</label>
            <RetroInput
              name="divisionName"
              placeholder="e.g., A"
              value={form.divisionName}
              onChange={onChange}
              required
            />
          </div>

          {/* Enrollment No. */}
          <div className="md:col-span-2">
            <label className="mb-2 block text-white">Enrollment No.</label>
            <RetroInput
              name="enrollmentNo"
              placeholder="Enrollment Number"
              value={form.enrollmentNo}
              onChange={onChange}
              required
            />
          </div>

          <div className="md:col-span-2">
            <RetroButton type="submit" disabled={saving}>
              {saving ? "Saving…" : "Finish Setup"}
            </RetroButton>
          </div>
        </form>
      </RetroCard>
    </PageShell>
  );
}
