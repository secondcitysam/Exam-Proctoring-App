// src/pages/student/StudentTakeExam.jsx
import { useEffect, useMemo, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import client from "../../api/client";
import {
  getPaper, saveAnswer, submitAttempt,
  proctorObjectSnapshot, reportClientEvent
} from "../../api/exam";
import PageShell from "../../components/PageShell";
import { RetroButton } from "../../components/RetroInput";
import RetroCard from "../../components/RetroCard";

const ML_BASE = "/ml"; // via Vite proxy

function useQuery() {
  const { search } = useLocation();
  return useMemo(() => new URLSearchParams(search), [search]);
}

async function safeFetchJSON(url, options) {
  const r = await fetch(url, options);
  const ct = r.headers.get("content-type") || "";
  const isJSON = ct.includes("application/json");
  const body = isJSON ? await r.json().catch(() => null) : null;
  if (!r.ok) {
    const msg = body?.message || body?.detail || `HTTP ${r.status}`;
    throw new Error(msg);
  }
  if (!isJSON) throw new Error("No response body");
  return body;
}

// ---- ML helpers ----
async function verifyLive(referenceFile, frames) {
  const fd = new FormData();
  fd.append("reference", referenceFile, referenceFile.name || "ref.jpg");
  frames.forEach((b, i) => fd.append("frame", b, `f${i}.jpg`));
  return safeFetchJSON(`${ML_BASE}/face/verify_live`, { method: "POST", body: fd });
}
async function enrollRef(attemptId, referenceFile) {
  const fd = new FormData();
  fd.append("attempt_id", String(attemptId));
  fd.append("reference", referenceFile, referenceFile.name || "ref.jpg");
  return safeFetchJSON(`${ML_BASE}/face/enroll`, { method: "POST", body: fd });
}
async function verifyFrame(attemptId, frameBlob) {
  const fd = new FormData();
  fd.append("attempt_id", String(attemptId));
  fd.append("frame", frameBlob, "frame.jpg");
  return safeFetchJSON(`${ML_BASE}/face/verify_frame`, { method: "POST", body: fd });
}
async function countFaces(frameBlob) {
  const fd = new FormData();
  fd.append("frame", frameBlob, "f.jpg");
  // canonical path of the updated service
  return safeFetchJSON(`${ML_BASE}/detect/faces`, { method: "POST", body: fd });
}
async function detectObjects(frameBlob) {
  const fd = new FormData();
  fd.append("frame", frameBlob, "frame.jpg");
  return safeFetchJSON(`${ML_BASE}/detect/objects`, { method: "POST", body: fd });
}
// ---- NEW ML helpers ----
async function detectGaze(frameBlob) {
  const fd = new FormData();
  fd.append("frame", frameBlob, "f.jpg");
  return safeFetchJSON(`${ML_BASE}/detect/gaze`, { method: "POST", body: fd }); // {looking_away, yaw_deg, pitch_deg, conf}
}
async function vadChunk(wavBlob) {
  const fd = new FormData();
  fd.append("audio", wavBlob, "chunk.wav");
  return safeFetchJSON(`${ML_BASE}/audio/vad`, { method: "POST", body: fd });   // {speech_detected, level_dbfs}
}

export default function StudentTakeExam() {
  const { testId } = useParams();
  const nav = useNavigate();

  const [authed, setAuthed] = useState(false);
  const [me, setMe] = useState(null);

  const [phase, setPhase] = useState("pre"); // 'pre' | 'exam'

  // camera
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const [camErr, setCamErr] = useState("");

  // pre
  const refInput = useRef(null);
  const [verifying, setVerifying] = useState(false);
  const [info, setInfo] = useState("");
  const [err, setErr] = useState("");
const [warnBanner, setWarnBanner] = useState(null);
  // paper / attempt
  const [paper, setPaper] = useState(null);
  const [attemptId, setAttemptId] = useState(null);

  // loops
  const verifyTimerRef = useRef(null);
  const multiFaceTimerRef = useRef(null);
  const objectTimerRef = useRef(null);
  const gazeTimerRef = useRef(null);          // NEW: gaze loop

  // audio/VAD
  const voiceRecRef = useRef(null);           // NEW: MediaRecorder
  const voiceStreamRef = useRef(null);        // NEW: mic stream
  const voiceStopRef = useRef(null);          // NEW: stop fn

  // answers
  const [ansMap, setAnsMap] = useState({});
  const [currentIdx, setCurrentIdx] = useState(0);

  // --- Fullscreen helpers/state (robust + status strip) ---
  const fsGraceTimerRef = useRef(null);
  const fsGraceActiveRef = useRef(false);        // true during fullscreen/tab grace
  const [fsPrompt, setFsPrompt] = useState(false); // overlay for fresh gesture
  const [fsWanted, setFsWanted] = useState(false);
  const [isFS, setIsFS] = useState(!!document.fullscreenElement);
  const fsEnteredAtRef = useRef(0);
  const [showFSButton, setShowFSButton] = useState(false);

  // --- Non-blocking notices (toast stack) ---
  const [notices, setNotices] = useState([]); // {id, kind:'info'|'warn'|'error'|'success', text}
  function pushNotice(kind, text, ttlMs = 5000) {
    const id = `${Date.now()}_${Math.random().toString(36).slice(2,8)}`;
    setNotices((xs) => [...xs, { id, kind, text }]);
    if (ttlMs > 0) {
      setTimeout(() => {
        setNotices((xs) => xs.filter((n) => n.id !== id));
      }, ttlMs);
    }
  }


  // NEW: central counters + autosubmit on limit
  const warnCountsRef = useRef({
    MULTI_FACE: 0,
    GAZE_AWAY: 0,
    TAB_SWITCH: 0,
    FULLSCREEN_EXIT: 0,
    FACE_MISMATCH: 0
  });

  async function warnAndMaybeAutoSubmit(kind, message, limit) {
    // Always show a toast
    pushNotice("warn", message);

    // Nothing to count? then just show banner
    if (!paper?.attemptId) {
      setWarnBanner({ kind: "warn", text: message });
      return;
    }

    // Increase local counter for this kind
    warnCountsRef.current[kind] = (warnCountsRef.current[kind] || 0) + 1;
    const count = warnCountsRef.current[kind];

    // Reflect count in toast + banner
    const limitNum = Number(limit || 0);
    const withCount = limitNum > 0 ? `${message} (${count}/${limitNum})` : message;

    pushNotice("warn", withCount);
    setWarnBanner({ kind: "warn", text: withCount, count, limit: limitNum });

    // Auto-submit on limit
    if (limitNum > 0 && count >= limitNum) {
      const finalMsg = "Warning limit reached. Your exam will be auto-submitted.";
      pushNotice("error", finalMsg, 4000);
      setWarnBanner({ kind: "error", text: finalMsg, count, limit: limitNum });
      try { await submitAttempt(paper.attemptId); } catch {}
      setTimeout(() => nav("/student/home", { replace: true }), 1200);
    }
  }




  function startFsGrace(ms = 2500) {
    fsGraceActiveRef.current = true;
    if (fsGraceTimerRef.current) clearTimeout(fsGraceTimerRef.current);
    fsGraceTimerRef.current = setTimeout(() => {
      fsGraceActiveRef.current = false;
    }, ms);
  }

  function inFullscreen() {
    return !!(document.fullscreenElement || document.webkitFullscreenElement || document.msFullscreenElement);
  }

  function requestFullscreenSync(el) {
    try {
      if (el.requestFullscreen) { el.requestFullscreen(); return true; }
      if (el.webkitRequestFullscreen) { el.webkitRequestFullscreen(); return true; } // Safari
      if (el.msRequestFullscreen) { el.msRequestFullscreen(); return true; }
    } catch {}
    return false;
  }

  async function ensureFullscreenAsync() {
    const el = document.documentElement;
    try {
      if (!inFullscreen()) {
        if (el.requestFullscreen) await el.requestFullscreen();
        else if (el.webkitRequestFullscreen) el.webkitRequestFullscreen();
        else if (el.msRequestFullscreen) el.msRequestFullscreen();
      }
    } catch {}
  }

  useEffect(() => {
    const onFSError = () => {
      if (phase === "exam" && paper?.test?.fullScreenLockEnabled && !inFullscreen()) {
        setFsPrompt(true);
      }
    };
    document.addEventListener("fullscreenerror", onFSError);
    return () => document.removeEventListener("fullscreenerror", onFSError);
  }, [phase, paper?.test?.fullScreenLockEnabled]);

  // --- helper: (re)attach stream to whichever <video> is currently in the DOM ---
  const attachStreamToVideo = async () => {
    const v = videoRef.current;
    const s = streamRef.current;
    if (!v || !s) return;
    try {
      v.srcObject = s;
      v.muted = true;
      v.playsInline = true;
      if (v.readyState >= 2) {
        await v.play().catch(() => {});
      } else {
        await new Promise((res) => {
          const onMeta = async () => {
            v.removeEventListener("loadedmetadata", onMeta);
            try { await v.play(); } catch {}
            res();
          };
          v.addEventListener("loadedmetadata", onMeta, { once: true });
        });
      }
    } catch (e) {
      console.warn("attachStreamToVideo failed:", e);
    }
  };

  useEffect(() => {
    let alive = true;
    (async () => {
      try {
        const { data } = await client.get("/api/auth/me");
        const roles = data?.roles || [];
        const isStudent = roles.includes("ROLE_STUDENT") || roles.includes("STUDENT");
        if (!isStudent) throw new Error("Not a student");
        if (!alive) return;
        setMe(data);
        setAuthed(true);

            const t =
                  localStorage.getItem("access_token") ||
                  sessionStorage.getItem("access_token") ||
                  localStorage.getItem("token") ||
                  sessionStorage.getItem("token");
                if (t) {
                  client.defaults.headers.common.Authorization = `Bearer ${t}`;
                }
      } catch {
        nav("/login", { replace: true });
      }
    })();
    return () => { alive = false; };
  }, [nav]);

  function authHeaders() {
    const t = localStorage.getItem("access_token");
    return t ? { Authorization: `Bearer ${t}` } : {};
  }
function handleAxiosAuthError(e) {
  const code = e?.response?.status;
  if (code === 401) { // only 401 => not authenticated
    setErr("Your session expired or you’re not signed in. Redirecting to login…");
    nav("/login", { replace: true });
    return true;
  }
  // 403 should surface the server message (e.g., "Face verification required before starting")
  return false;
}


  // camera start once on mount; keep same stream across phases
  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: "user", width: { ideal: 640 }, height: { ideal: 480 } },
          audio: false
        });
        if (!mounted) { stream.getTracks().forEach(t => t.stop()); return; }
        streamRef.current = stream;
        await attachStreamToVideo();
      } catch (e) {
        setCamErr(e?.message || "Allow camera permissions.");
      }
    })();
    return () => {
      mounted = false;
      if (streamRef.current) {
        streamRef.current.getTracks().forEach(t => t.stop());
        streamRef.current = null;
      }
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // re-attach stream on phase change
  useEffect(() => {
    attachStreamToVideo();
    const onVis = () => { if (!document.hidden) attachStreamToVideo(); };
    document.addEventListener("visibilitychange", onVis);
    return () => document.removeEventListener("visibilitychange", onVis);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [phase]);

  // manual camera fixer
  async function fixCamera() {
    setCamErr("");
    try {
      if (!streamRef.current || streamRef.current.getVideoTracks().every(t => t.readyState !== "live")) {
        streamRef.current = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: "user", width: { ideal: 640 }, height: { ideal: 480 } },
          audio: false
        });
      }
      await attachStreamToVideo();
    } catch (e) {
      setCamErr(e?.message || "Failed to (re)start camera.");
    }
  }

  // 🔒 NEW: disable copy/paste (Ctrl|Cmd+C / V) and related shortcuts during the exam
  useEffect(() => {
    if (phase !== "exam" || !paper?.attemptId) return;

    const onKeyDown = (e) => {
      const key = (e.key || "").toLowerCase();
      const mod = e.ctrlKey || e.metaKey;

      // Block Ctrl/Cmd + C / V (and optionally X, A, S, P)
      if (mod && ["c", "v", "x", "a", "s", "p"].includes(key)) {
        e.preventDefault();
        e.stopPropagation();
        reportClientEvent(paper.attemptId, {
          type: "KEYBLOCK",
          message: `Blocked ${e.metaKey ? "Cmd" : "Ctrl"}+${key.toUpperCase()}`
        }).catch(() => {});
      }

      // Optionally block PrintScreen key
      if (key === "printscreen") {
        e.preventDefault();
        e.stopPropagation();
      }
    };

    const preventClipboard = (ev) => {
      ev.preventDefault();
      ev.stopPropagation();
    };

    window.addEventListener("keydown", onKeyDown, true);
    document.addEventListener("copy", preventClipboard, true);
    document.addEventListener("cut", preventClipboard, true);
    document.addEventListener("paste", preventClipboard, true);

    return () => {
      window.removeEventListener("keydown", onKeyDown, true);
      document.removeEventListener("copy", preventClipboard, true);
      document.removeEventListener("cut", preventClipboard, true);
      document.removeEventListener("paste", preventClipboard, true);
    };
  }, [phase, paper?.attemptId]);

  // snapshot
  async function snapBlob(w=320,h=240,q=0.7) {
    const v = videoRef.current;
    if (!v || !v.videoWidth) throw new Error("Camera not ready");
    const c = document.createElement("canvas");
    c.width = w; c.height = h;
    c.getContext("2d").drawImage(v,0,0,w,h);
    return new Promise(res => c.toBlob(res, "image/jpeg", q));
  }

  // ===== NEW: mic stream management for background voice detection =====
  useEffect(() => {
    // --- NEW: read admin config ---
    const wantVoice = (paper?.test?.audioAnomalyEnabled ?? false);
    const maxVoiceWarn = paper?.test?.audioWarnBeforeAutoSubmit ?? 0;
    let voiceWarnings = 0;

    if (phase !== "exam" || !paper?.attemptId || !wantVoice) return;

    let stopped = false;
    (async () => {
      try {
        const astream = await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
        if (stopped) { astream.getTracks().forEach(t => t.stop()); return; }
        voiceStreamRef.current = astream;

        const rec = new MediaRecorder(astream);
        voiceRecRef.current = rec;

        rec.ondataavailable = async (ev) => {
          if (!ev.data || !ev.data.size) return;
          try {
            const buf = await ev.data.arrayBuffer();
            const ac = new (window.AudioContext || window.webkitAudioContext)();
            const abuf = await ac.decodeAudioData(buf.slice(0));
            const ch = 1;
            const data = abuf.getChannelData(0);
            const sr = abuf.sampleRate;

            const samples = new Int16Array(data.length);
            for (let i=0;i<data.length;i++) {
              const x = Math.max(-1, Math.min(1, data[i]));
              samples[i] = x < 0 ? x * 0x8000 : x * 0x7FFF;
            }

            const wavBuffer = new ArrayBuffer(44 + samples.length * 2);
            const view = new DataView(wavBuffer);
            const writeString = (v,o,str)=>{ for (let i=0;i<str.length;i++) v.setUint8(o+i, str.charCodeAt(i)); };
            let off = 0;
            writeString(view, off, 'RIFF'); off+=4;
            view.setUint32(off, 36 + samples.length*2, true); off+=4;
            writeString(view, off, 'WAVE'); off+=4;
            writeString(view, off, 'fmt '); off+=4;
            view.setUint32(off, 16, true); off+=4;
            view.setUint16(off, 1, true); off+=2;
            view.setUint16(off, ch, true); off+=2;
            view.setUint32(off, sr, true); off+=4;
            view.setUint32(off, sr * ch * 2, true); off+=4;
            view.setUint16(off, ch * 2, true); off+=2;
            view.setUint16(off, 16, true); off+=2;
            writeString(view, off, 'data'); off+=4;
            view.setUint32(off, samples.length*2, true); off+=4;
            new Int16Array(wavBuffer, 44).set(samples);

            const wavBlob = new Blob([view], { type: "audio/wav" });
            const r = await vadChunk(wavBlob);

   if (r?.speech_detected) {
     voiceWarnings++;
     const msg = `Background speech detected (${voiceWarnings}/${maxVoiceWarn}).`;
     pushNotice("warn", msg);
     setWarnBanner({ kind: "warn", text: msg, count: voiceWarnings, limit: maxVoiceWarn });
     reportClientEvent(paper.attemptId, { type: "VOICE", message: "Background speech detected" }).catch(()=>{});

     if (maxVoiceWarn > 0 && voiceWarnings >= maxVoiceWarn) {
       const finalMsg = "Too many background voice warnings. Auto-submitting…";
       setWarnBanner({ kind: "error", text: finalMsg, count: voiceWarnings, limit: maxVoiceWarn });
       pushNotice("error", finalMsg, 4000);
       try { await submitAttempt(paper.attemptId); } catch {}
       setTimeout(()=> nav("/student/home", {replace:true}), 1200);
     }
   }

            ac.close();
          } catch {}
        };

        rec.start(1500);
        voiceStopRef.current = () => {
          try { rec.stop(); } catch {}
          astream.getTracks().forEach(t => t.stop());
          voiceRecRef.current = null;
          voiceStreamRef.current = null;
        };

      } catch {
        // mic denied or unavailable — ignore silently
      }
    })();

    return () => {
      stopped = true;
      if (voiceStopRef.current) { voiceStopRef.current(); voiceStopRef.current = null; }
    };
  }, [phase, paper?.attemptId, paper?.test?.audioAnomalyEnabled, paper?.test?.audioWarnBeforeAutoSubmit]);

  // PRE: verify then start exam + enroll reference
  async function onVerifyAndEnter() {
    setErr(""); setInfo(""); setVerifying(true);

    // Try to enter fullscreen *immediately* inside the click gesture (non-blocking).
    requestFullscreenSync(document.documentElement);

    try {
      if (!authed) throw new Error("Please log in first.");

      const refFile = refInput.current?.files?.[0];
      if (!refFile) throw new Error("Upload a clear face photo first.");

      // capture frames
      const frames = [];
      for (let i=0;i<5;i++){
        const b = await snapBlob();
        frames.push(b);
        await new Promise(r => setTimeout(r, 150));
      }

      // strict ML compare
      const v = await verifyLive(refFile, frames);
      setInfo(v.message || "");
      if (!v.verified) throw new Error("Face verification failed. Try better lighting/centering.");

await client.post(`/api/student/tests/${testId}/mark-face-verified`, { ok: true });

const { data: startOut } = await client.post(
  `/api/student/tests/${testId}/start`, {}
);


      const aId = startOut.attemptId;
      setAttemptId(aId);

      await enrollRef(aId, refFile);

      const p = await getPaper(Number(testId));
      setPaper(p);
      setPhase("exam");
      setInfo("Face verified. Exam started.");

      // fullscreen snapshot + attempt again with grace & UI states
      const wantFS = !!p?.test?.fullScreenLockEnabled;
      setFsWanted(wantFS);
      fsEnteredAtRef.current = Date.now();
      if (wantFS) {
        try {
          startFsGrace();
          await ensureFullscreenAsync();
          setIsFS(inFullscreen());
          setShowFSButton(!inFullscreen());
          if (!inFullscreen()) setFsPrompt(true);
        } catch {
          setShowFSButton(true);
          setFsPrompt(true);
        }
      }
      // Also start grace for anti-tab at entry
      if (p?.test?.antiTabSwitchEnabled) startFsGrace();

   } catch (e) {
     if (!handleAxiosAuthError(e)) {
       const msg = e?.response?.data?.message || e?.response?.data?.error || e.message || "Verify/start failed.";
       setErr(msg);
       pushNotice("error", msg, 6000);
     }
   } finally {

      setVerifying(false);
    }
  }

  // ===== NEW: mic stream management for background voice detection =====
  useEffect(() => {
    // default-enable if backend flag is missing
    const wantVoice = (paper?.test?.voiceDetectionEnabled ?? true);
    if (phase !== "exam" || !paper?.attemptId || !wantVoice) return;

    let stopped = false;
    (async () => {
      try {
        const astream = await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
        if (stopped) { astream.getTracks().forEach(t => t.stop()); return; }
        voiceStreamRef.current = astream;

        // Prefer audio/webm; browsers will adapt
        const rec = new MediaRecorder(astream);
        voiceRecRef.current = rec;

        rec.ondataavailable = async (ev) => {
          if (!ev.data || !ev.data.size) return;
          try {
            // Convert to WAV in-browser (simple PCM16)
            const buf = await ev.data.arrayBuffer();
            const ac = new (window.AudioContext || window.webkitAudioContext)();
            const abuf = await ac.decodeAudioData(buf.slice(0));
            const ch = 1;
            const data = abuf.getChannelData(0);
            const sr = abuf.sampleRate;

            function floatTo16BitPCM(s) {
              const x = Math.max(-1, Math.min(1, s));
              return x < 0 ? x * 0x8000 : x * 0x7FFF;
            }
            const samples = new Int16Array(data.length);
            for (let i=0;i<data.length;i++) samples[i] = floatTo16BitPCM(data[i]);

            const wavBuffer = new ArrayBuffer(44 + samples.length * 2);
            const view = new DataView(wavBuffer);
            const writeString = (v,o,str)=>{ for (let i=0;i<str.length;i++) v.setUint8(o+i, str.charCodeAt(i)); };
            let off = 0;
            writeString(view, off, 'RIFF'); off+=4;
            view.setUint32(off, 36 + samples.length*2, true); off+=4;
            writeString(view, off, 'WAVE'); off+=4;
            writeString(view, off, 'fmt '); off+=4;
            view.setUint32(off, 16, true); off+=4;
            view.setUint16(off, 1, true); off+=2;
            view.setUint16(off, ch, true); off+=2;
            view.setUint32(off, sr, true); off+=4;
            view.setUint32(off, sr * ch * 2, true); off+=4;
            view.setUint16(off, ch * 2, true); off+=2;
            view.setUint16(off, 16, true); off+=2;
            writeString(view, off, 'data'); off+=4;
            view.setUint32(off, samples.length*2, true); off+=4;
            new Int16Array(wavBuffer, 44).set(samples);

            const wavBlob = new Blob([view], { type: "audio/wav" });
            const r = await vadChunk(wavBlob);
            if (r?.speech_detected) {
              pushNotice("warn", `Background speech detected (${r.level_dbfs.toFixed(1)} dBFS).`);
              reportClientEvent(paper.attemptId, { type: "VOICE", message: "Background speech detected" }).catch(()=>{});
            }
            ac.close();
          } catch {}
        };

        rec.start(1500); // chunk every ~1.5s
        voiceStopRef.current = () => {
          try { rec.stop(); } catch {}
          astream.getTracks().forEach(t => t.stop());
          voiceRecRef.current = null;
          voiceStreamRef.current = null;
        };

      } catch {
        // mic denied or unavailable — ignore silently
      }
    })();

    return () => {
      stopped = true;
      if (voiceStopRef.current) { voiceStopRef.current(); voiceStopRef.current = null; }
    };
  }, [phase, paper?.attemptId, paper?.test?.voiceDetectionEnabled]);

  // ===== Proctor loops (ML-first; Spring for policy) =====
  useEffect(() => {
    if (verifyTimerRef.current) clearInterval(verifyTimerRef.current);
    if (multiFaceTimerRef.current) clearInterval(multiFaceTimerRef.current);
    if (objectTimerRef.current) clearInterval(objectTimerRef.current);
    if (gazeTimerRef.current) clearInterval(gazeTimerRef.current);

    if (phase !== "exam" || !paper?.attemptId) return;

    // Allow sane defaults if flags missing
    const flags = {
      ...paper?.test,
      multiFaceEnabled: paper?.test?.multiFaceEnabled ?? true,
      objectDetectionEnabled: paper?.test?.objectDetectionEnabled ?? true,
      faceVerificationEnabled: paper?.test?.faceVerificationEnabled ?? true,
      gazeDetectionEnabled: paper?.test?.gazeDetectionEnabled ?? true,
    };

    // 1) same-person verify every 60s
       if (flags.faceVerificationEnabled) {
         verifyTimerRef.current = setInterval(async () => {
           try {
             const b = await snapBlob();
             const r = await verifyFrame(paper.attemptId, b);
             if (!r?.verified) {
               await warnAndMaybeAutoSubmit(
                 "FACE_MISMATCH",
                 r?.message || "Face mismatch detected.",
                 paper?.test?.faceWarnBeforeAutoSubmit ?? 0
               );
             }
           } catch {}
         }, 60000);
       }

    // 2) multi-face (ML) every 7s
    if (flags.multiFaceEnabled) {
      multiFaceTimerRef.current = setInterval(async () => {
        try {
          const b = await snapBlob();
          const r = await countFaces(b); // { count }
          if ((r?.count ?? 0) >= 2) {
            try {
              await reportClientEvent(paper.attemptId, { type: "MULTI_FACE", message: `Multiple faces detected (${r.count})` });
            } catch {}
            await warnAndMaybeAutoSubmit(
              "MULTI_FACE",
              `Multiple faces detected (${r.count}).`,
              paper?.test?.multiFaceWarnBeforeAutoSubmit ?? 0
            );
          }
        } catch {}
      }, 7000);
    }

        // 2.5) NEW: gaze / "eyestray" every 5s
        if (flags.gazeDetectionEnabled) {
          gazeTimerRef.current = setInterval(async () => {
            try {
              const b = await snapBlob();
              const g = await detectGaze(b); // {looking_away, yaw_deg, pitch_deg}
              if (g?.looking_away) {
                try {
                  await reportClientEvent(paper.attemptId, {
                    type: "GAZE_AWAY",
                    message: `Yaw=${g.yaw_deg?.toFixed(1)}, Pitch=${g.pitch_deg?.toFixed(1)}`
                  });
                } catch {}
                await warnAndMaybeAutoSubmit(
                  "GAZE_AWAY",
                  `Looking away (yaw ${g.yaw_deg?.toFixed(0)}°, pitch ${g.pitch_deg?.toFixed(0)}°).`,
                  paper?.test?.gazeWarnBeforeAutoSubmit ?? 0
                );
              }
            } catch {}
          }, 5000);
        }

        // 3) object detection (ML first) every 7s
           // 3) object detection (ML first) every 7s
           if (flags.objectDetectionEnabled) {
             objectTimerRef.current = setInterval(async () => {
               try {
                 const b = await snapBlob();
                 const o = await detectObjects(b); // { detections: [...] }
                 const found = Array.isArray(o?.detections) ? o.detections : [];
                 if (found.length === 0) return;

               const r = await proctorObjectSnapshot(paper.attemptId, b);
               if (r?.warningAdded) {
                 const m = r?.message || "Suspicious object detected.";
                 pushNotice("warn", m);
                 // We don’t know the server-side object limit here, but the server will also autosubmit if needed.
                 setWarnBanner({ kind: "warn", text: m });
               }
               if (r?.autoSubmitted) {
                 const m = r?.message || "Auto-submitted due to violation.";
                 pushNotice("error", m, 4000);
                 setWarnBanner({ kind: "error", text: m });
                 setTimeout(() => nav("/student/home", { replace:true }), 1200);
               }

               } catch {}
             }, 7000);
           }

           return () => {

      if (verifyTimerRef.current) clearInterval(verifyTimerRef.current);
      if (multiFaceTimerRef.current) clearInterval(multiFaceTimerRef.current);
      if (objectTimerRef.current) clearInterval(objectTimerRef.current);
      if (gazeTimerRef.current) clearInterval(gazeTimerRef.current);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [phase, paper?.attemptId, paper?.test?.faceVerificationEnabled, paper?.test?.multiFaceEnabled, paper?.test?.objectDetectionEnabled, paper?.test?.gazeDetectionEnabled]);

  // ===== Anti-tab & Fullscreen (only if enabled) =====
  useEffect(() => {
    if (phase !== "exam" || !paper?.attemptId) return;
    const flags = paper?.test || {};
    const cleanups = [];

    if (flags.fullScreenLockEnabled) {
      setFsWanted(true);

      const onFsChange = () => {
        const nowIsFS = inFullscreen();
        setIsFS(nowIsFS);
        if (nowIsFS) setShowFSButton(false);
      };
      document.addEventListener("fullscreenchange", onFsChange);
      cleanups.push(() => document.removeEventListener("fullscreenchange", onFsChange));

      const GRACE_MS = 3000;
      const fsTimer = setInterval(async () => {
        const pastGrace = Date.now() - fsEnteredAtRef.current >= GRACE_MS;
        if (pastGrace && !inFullscreen()) {
          try {
            await reportClientEvent(paper.attemptId, { type: "FULLSCREEN_EXIT", message: "Exited full-screen" });
          } catch {}
          await warnAndMaybeAutoSubmit(
            "FULLSCREEN_EXIT",
            "Full-screen was exited. Please stay in full-screen during the exam.",
            paper?.test?.antiTabWarnBeforeAutoSubmit ?? 0
          );
          try {
            startFsGrace();
            await ensureFullscreenAsync();
            setIsFS(inFullscreen());
            setShowFSButton(!inFullscreen());
            if (!inFullscreen()) setFsPrompt(true);
          } catch {
            setShowFSButton(true);
            setFsPrompt(true);
          }
        }
      }, 1500);
      cleanups.push(() => clearInterval(fsTimer));


      const onKey = (e) => {
        const k = e.key?.toLowerCase();
        if (k === "f11" || (e.ctrlKey && ["l","t","n","p","w"].includes(k)) || (e.metaKey && ["l","t","n","p","w"].includes(k))) {
          e.preventDefault(); e.stopPropagation();
        }
      };
      window.addEventListener("keydown", onKey);
      cleanups.push(() => window.removeEventListener("keydown", onKey));

      const preventContext = (e) => e.preventDefault();
      window.addEventListener("contextmenu", preventContext);
      cleanups.push(() => window.removeEventListener("contextmenu", preventContext));
    } else {
      setFsWanted(false);
      setShowFSButton(false);
    }

      if (flags.antiTabSwitchEnabled) {
        const onVisibility = () => {
          if (document.hidden && !fsGraceActiveRef.current) {
            reportClientEvent(paper.attemptId, { type: "TAB_SWITCH", message: "Tab hidden/blurred" }).catch(() => {});
            warnAndMaybeAutoSubmit(
              "TAB_SWITCH",
              "Tab switch detected. Please stay on the exam tab.",
              paper?.test?.antiTabWarnBeforeAutoSubmit ?? 0
            );
          }
        };
        document.addEventListener("visibilitychange", onVisibility);
        cleanups.push(() => document.removeEventListener("visibilitychange", onVisibility));

        const onBlur = () => {
          if (!fsGraceActiveRef.current) {
            reportClientEvent(paper.attemptId, { type: "TAB_SWITCH", message: "Window blurred" }).catch(() => {});
            warnAndMaybeAutoSubmit(
              "TAB_SWITCH",
              "Window lost focus. Please stay on the exam window.",
              paper?.test?.antiTabWarnBeforeAutoSubmit ?? 0
            );
          }
        };
        window.addEventListener("blur", onBlur);
        cleanups.push(() => window.removeEventListener("blur", onBlur));

        const onFocus = () => {
          if (flags.fullScreenLockEnabled && !inFullscreen()) {
            startFsGrace();
            ensureFullscreenAsync().then(() => {
              setIsFS(inFullscreen());
              if (!inFullscreen()) setFsPrompt(true);
            });
          }
        };

}
    return () => {
      cleanups.forEach(fn => fn());
      if (fsGraceTimerRef.current) {
        clearTimeout(fsGraceTimerRef.current);
        fsGraceTimerRef.current = null;
      }
      fsGraceActiveRef.current = false;
    };
  }, [phase, paper?.attemptId, paper?.test?.fullScreenLockEnabled, paper?.test?.antiTabSwitchEnabled]);


// --------- RENDER ---------
 // --------- RENDER ---------
   const qs = paper?.questions || [];
   const q  = qs[currentIdx];

   return (
     <>
       {phase === "pre" ? (
         <PageShell title="Verify your face to enter">
           <p className="mb-2">
             <Link to={`/student/exams/${testId}`} className="text-white/70 hover:text-phosphor">← Back</Link>
           </p>
           {err && <div className="mb-2 text-red-400">{err}</div>}
           {info && <div className="mb-2 text-emerald-400">{info}</div>}

           <div className="flex flex-wrap items-start gap-4">
             <RetroCard className="p-3">
               <video
                 ref={videoRef}
                 autoPlay
                 playsInline
                 muted
                 className="h-[240px] w-[320px] rounded-lg border border-crt-line bg-black"
               />
               <div className="mt-2 flex items-center gap-2">
                 <RetroButton type="button" onClick={fixCamera}>Fix Camera</RetroButton>
                 <small className="text-white/60">
                   If you see a black box, allow camera permissions.
                 </small>
               </div>
               {camErr && <div className="mt-2 text-red-400">{camErr}</div>}
             </RetroCard>

             <RetroCard className="min-w-[280px] p-4">
               <label className="mb-2 block font-semibold text-white">Upload your face photo</label>
               <input
                 ref={refInput}
                 type="file"
                 accept="image/*"
                 className="w-full rounded-lg border border-crt-line bg-crt-card/70 px-3 py-2 text-white/90"
               />
               <div className="mt-3">
                 <RetroButton type="button" onClick={onVerifyAndEnter} disabled={verifying}>
                   {verifying ? "Verifying…" : "Verify & Enter Exam"}
                 </RetroButton>
               </div>
               <small className="mt-2 block text-white/60">
                 We compare your uploaded photo to several live camera frames.
               </small>
             </RetroCard>
           </div>
         </PageShell>
       ) : !paper ? (
         <PageShell title={`Exam #${testId}`}>
           <p className="mb-2">
             <Link to={`/student/exams/${testId}`} className="text-white/70 hover:text-phosphor">← Back</Link>
           </p>
           <div className="text-white/80">Loading paper…</div>
         </PageShell>
       ) : (
         <PageShell title={`${paper.test?.name} `} subtitle={`(${paper.test?.testCode})`}>
           {/* Fullscreen overlay prompt (fresh gesture) */}
           {paper?.test?.fullScreenLockEnabled && fsPrompt && (
             <div className="fixed inset-0 z-[9999] flex items-center justify-center bg-black/90">
               <div className="w-[min(92vw,520px)] rounded-2xl border border-crt-line bg-crt-card/90 p-6 text-white">
                 <div className="mb-3 text-xl font-semibold">Enter Full-Screen</div>
                 <p className="mb-4 text-white/80">
                   Your browser blocked automatic fullscreen. Click below to continue in full-screen (required for this exam).
                 </p>
                 <div className="flex gap-3">
                   <RetroButton
                     type="button"
                     onClick={() => {
                       startFsGrace();
                       setFsPrompt(false);
                       const ok = requestFullscreenSync(document.documentElement);
                       setIsFS(inFullscreen());
                       if (!ok || !inFullscreen()) {
                         setFsPrompt(true);
                       } else {
                         setShowFSButton(false);
                       }
                     }}
                   >
                     Enter Full-Screen & Continue
                   </RetroButton>
                   <RetroButton type="button" onClick={() => nav("/student/home", { replace: true })}>
                     Exit Exam
                   </RetroButton>
                 </div>
               </div>
             </div>
           )}

           {/* Notice stack (top-right) */}
           <div className="pointer-events-none fixed right-3 top-3 z-[9998] flex w-[min(92vw,380px)] flex-col gap-2">
             {notices.map((n) => (
               <div
                 key={n.id}
                 className={[
                   "pointer-events-auto rounded-lg border px-3 py-2 shadow",
                   n.kind === "warn"
                     ? "border-amber-400/60 bg-amber-900/30 text-amber-100"
                     : n.kind === "error"
                     ? "border-red-400/60 bg-red-900/30 text-red-100"
                     : n.kind === "success"
                     ? "border-emerald-400/60 bg-emerald-900/30 text-emerald-100"
                     : "border-sky-400/60 bg-sky-900/30 text-sky-100",
                 ].join(" ")}
               >
                 <div className="text-sm">{n.text}</div>
               </div>
             ))}
           </div>

           <div className="mb-3 flex items-start justify-between gap-4">
             <div>
               <div className="text-white/70">
                 Answered: {qs.filter((x) => ansMap[x.id] !== undefined).length}/{qs.length}
               </div>
               {fsWanted && !isFS && (
                 <div className="mt-2 flex items-center gap-2">
                   <span className="text-amber-300 text-sm">Full-screen is required.</span>
                   {showFSButton && (
                     <RetroButton
                       type="button"
                       onClick={async () => {
                         try {
                           startFsGrace();
                           await ensureFullscreenAsync();
                           setIsFS(inFullscreen());
                           if (inFullscreen()) setShowFSButton(false);
                           else setFsPrompt(true);
                         } catch {
                           setFsPrompt(true);
                         }
                       }}
                     >
                       Enter Full Screen
                     </RetroButton>
                   )}
                 </div>
               )}
             </div>
             <div>
               <video
                 ref={videoRef}
                 autoPlay
                 playsInline
                 muted
                 className="h-[160px] w-[240px] rounded-lg border border-crt-line bg-black"
               />
               <div className="mt-2 flex items-center gap-2">
                 <RetroButton type="button" onClick={fixCamera}>
                   Fix Camera
                 </RetroButton>
                 <small className="text-xs text-white/60">Camera is used for face / multi-face / object checks.</small>
               </div>
             </div>
           </div>


{/* Inline warning message box (no popups) */}
{warnBanner && (
  <div
    className={[
      "mb-3 rounded-xl border px-3 py-2",
      warnBanner.kind === "error" ? "border-red-400/60 bg-red-900/30 text-red-100" :
      warnBanner.kind === "warn"  ? "border-amber-400/60 bg-amber-900/30 text-amber-100" :
      warnBanner.kind === "success" ? "border-emerald-400/60 bg-emerald-900/30 text-emerald-100" :
      "border-sky-400/60 bg-sky-900/30 text-sky-100"
    ].join(" ")}
    role="status"
    aria-live="polite"
  >
    <div className="flex items-center justify-between gap-3">
      <div className="text-sm">
        {warnBanner.text}
        {typeof warnBanner?.count === "number" && typeof warnBanner?.limit === "number" && warnBanner.limit > 0 && (
          <span className="ml-2 opacity-80">
            ({warnBanner.count}/{warnBanner.limit})
          </span>
        )}
      </div>
      <button
        type="button"
        className="text-xs underline opacity-80 hover:opacity-100"
        onClick={() => setWarnBanner(null)}
        aria-label="Dismiss warning"
      >
        Dismiss
      </button>
    </div>
  </div>
)}


           <div className="grid gap-4 md:grid-cols-[240px_1fr]">
             {/* Question index */}
             <RetroCard>
               <div className="mb-2 font-semibold">Questions</div>
               <div className="grid grid-cols-4 gap-2">
                 {qs.map((qq, idx) => {
                   const answered = ansMap[qq.id] !== undefined;
                   const active = idx === currentIdx;
                   return (
                     <button
                       key={qq.id}
                       onClick={() => setCurrentIdx(idx)}
                       type="button"
                       className={[
                         "rounded-lg border px-0 py-2 text-sm",
                         active ? "border-phosphor ring-1 ring-phosphor" : "border-crt-line",
                         answered
                           ? active
                             ? "bg-emerald-900/30 text-white"
                             : "bg-emerald-900/20 text-white/90"
                           : active
                           ? "bg-crt-card/80 text-white"
                           : "bg-crt-card/60 text-white/80",
                       ].join(" ")}
                     >
                       {idx + 1}
                     </button>
                   );
                 })}
               </div>
             </RetroCard>

             {/* Active question */}
             <div>
               {q ? (
                 <RetroCard className="p-4">
                   <div className="mb-3">
                     <strong>Q{currentIdx + 1}.</strong>{" "}
                     <span className="whitespace-pre-wrap">{q.text}</span>{" "}
                     <span className="text-white/60">
                       ({q.marks} mark{q.marks === 1 ? "" : "s"})
                     </span>
                   </div>

                   <div className="grid gap-2">
                     {(q.options || []).map((opt, i) => {
                       const checked = ansMap[q.id] === i;
                       return (
                         <label
                           key={i}
                           className={[
                             "flex cursor-pointer items-center gap-3 rounded-xl border px-3 py-2",
                             checked ? "border-phosphor ring-1 ring-phosphor" : "border-crt-line",
                             "bg-crt-card/70",
                           ].join(" ")}
                         >
                           <input
                             type="radio"
                             name={`q_${q.id}`}
                             className="h-4 w-4 accent-phosphor"
                             checked={checked}
                             onChange={async () => {
                               setAnsMap((m) => ({ ...m, [q.id]: i }));
                               try {
                                 await saveAnswer(paper.attemptId, { questionId: q.id, choiceIndex: i });
                               } catch {}
                             }}
                           />
                           <span>{opt}</span>
                         </label>
                       );
                     })}
                   </div>
                 </RetroCard>
               ) : (
                 <RetroCard>No question selected.</RetroCard>
               )}

               <div className="mt-4">
                 <RetroButton
                   type="button"
                   onClick={async () => {
                     try {
                       const out = await submitAttempt(paper.attemptId);
                       setInfo("Submitted: " + out.status);
                       nav("/student/home", { replace: true });
                     } catch (e) {
                       setErr(e?.response?.data?.error || e?.message || "Submit failed");
                       pushNotice("error", e?.response?.data?.error || e?.message || "Submit failed");
                     }
                   }}
                 >
                   Submit Exam
                 </RetroButton>
               </div>
             </div>
           </div>
         </PageShell>
       )}
     </>
   );
 }
