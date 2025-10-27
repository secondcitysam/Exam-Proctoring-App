import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams, Link } from "react-router-dom";
import { startExam } from "../../api/exam";

// Retro kit
import PageShell from "../../components/PageShell";
import RetroCard from "../../components/RetroCard";
import { RetroButton } from "../../components/RetroInput";

export default function PreExamVerify() {
  const { testId } = useParams();
  const nav = useNavigate();
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const refFile = useRef(null);

  const [err, setErr] = useState("");
  const [info, setInfo] = useState("");
  const [busy, setBusy] = useState(false);

  // Start camera on mount
  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        const s = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: "user", width: { ideal: 640 }, height: { ideal: 480 } },
          audio: false
        });
        if (!mounted) { s.getTracks().forEach(t=>t.stop()); return; }
        streamRef.current = s;
        if (videoRef.current) {
          videoRef.current.srcObject = s;
          videoRef.current.muted = true;
          videoRef.current.playsInline = true;
          await videoRef.current.play().catch(()=>{});
        }
      } catch (e) {
        setErr(e?.message || "Camera permission denied");
      }
    })();
    return () => {
      if (streamRef.current) { streamRef.current.getTracks().forEach(t=>t.stop()); streamRef.current = null; }
    };
  }, []);

  function grabFrameBlob() {
    return new Promise((resolve, reject) => {
      const v = videoRef.current;
      if (!v || !v.videoWidth) return reject(new Error("No camera frame"));
      const w = 320, h = 240;
      const c = document.createElement("canvas");
      c.width = w; c.height = h;
      c.getContext("2d").drawImage(v, 0, 0, w, h);
      c.toBlob((b)=> b ? resolve(b) : reject(new Error("toBlob failed")), "image/jpeg", 0.7);
    });
  }

  async function onVerifyAndEnter() {
    setErr(""); setInfo(""); setBusy(true);
    try {
      const file = refFile.current?.files?.[0];
      if (!file) throw new Error("Please upload your face photo");

      const frames = [];
      for (let i=0; i<5; i++) {
        // eslint-disable-next-line no-await-in-loop
        await new Promise(r => setTimeout(r, 300));
        // eslint-disable-next-line no-await-in-loop
        const b = await grabFrameBlob();
        frames.push(b);
      }

      const fd = new FormData();
      fd.append("reference", file, file.name || "ref.jpg");
      frames.forEach((b, i) => fd.append("frame", b, `f${i}.jpg`));

      const res = await fetch("/ml/face/verify_live", { method: "POST", body: fd });
      const text = await res.text();
      let data;
      try { data = JSON.parse(text); } catch { throw new Error(`ML ${res.status}: ${text || "No response body"}`); }

      if (!res.ok || !data) throw new Error(data?.message || `ML ${res.status}`);
      if (!data.verified) throw new Error(data.message || "Face verification failed");

      setInfo(`Verified (score=${(data.score ?? 0).toFixed(3)})`);

      const out = await startExam(testId);
      try {
        const enr = new FormData();
        enr.append("attempt_id", String(out.attemptId));
        enr.append("reference", file, file.name || "ref.jpg");
        await fetch("/ml/face/enroll", { method: "POST", body: enr });
      } catch {}

      nav(`/student/exams/${testId}/take?attempt=${out.attemptId}`, { replace: true });
    } catch (e) {
      setErr(e?.message || "Verification failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <PageShell title="Verify your face to enter">
      <p className="mb-3">
        <Link to="/student/home" className="text-white/70 hover:text-phosphor">← Back</Link>
      </p>
      {err && <div className="mb-3 text-red-400">{err}</div>}
      {info && <div className="mb-3 text-emerald-400">{info}</div>}

      <div className="flex flex-wrap items-start gap-4">
        <RetroCard>
          <video ref={videoRef} autoPlay playsInline muted className="h-60 w-80 rounded-lg border border-crt-line bg-black" />
          <div className="mt-2 text-xs text-white/60">If you see a black box, allow camera permissions.</div>
        </RetroCard>

        <RetroCard className="min-w-[280px]">
          <label className="mb-2 block font-semibold text-white">Upload your face photo</label>
          <input ref={refFile} type="file" accept="image/*" className="mb-3 text-white/80" />
          <RetroButton type="button" disabled={busy} onClick={onVerifyAndEnter}>
            {busy ? "Verifying…" : "Verify & Enter Exam"}
          </RetroButton>
          <div className="mt-2 text-xs text-white/60">We compare your uploaded photo to several live camera frames.</div>
        </RetroCard>
      </div>
    </PageShell>
  );
}
