// src/api/exam.js
import client from "./client";

// ===== Listing & entry =====
export async function getUpcoming() {
  const { data } = await client.get("/api/student/upcoming");
  return data; // { tests: [...] }
}

export async function verifyFaceBefore(testId, file) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await client.post(`/api/student/tests/${testId}/verify-face`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data; // { verified, score, message }
}

export async function startExam(testId) {
  const { data } = await client.post(`/api/student/tests/${testId}/start`);
  return data; // { attemptId, status }
}

// ===== Taking the exam =====
export async function getPaper(testId) {
  const { data } = await client.get(`/api/student/tests/${testId}/paper`);
  return data; // { attemptId, test:{...}, questions:[...], answers:[...] }
}

export async function saveAnswer(attemptId, { questionId, choiceIndex }) {
  const { data } = await client.post(`/api/student/attempts/${attemptId}/answers`, {
    questionId, choiceIndex
  });
  return data; // { questionId, choiceIndex }
}

export async function submitAttempt(attemptId) {
  const { data } = await client.post(`/api/student/attempts/${attemptId}/submit`);
  return data; // { attemptId, status }
}

// ===== Proctoring =====
export async function proctorFaceSnapshot(attemptId, blobOrFile) {
  const form = new FormData();
  form.append("file", blobOrFile, "face.jpg");
  const { data } = await client.post(
    `/api/student/attempts/${attemptId}/proctor/face-snapshot`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data; // { ok, warningAdded, autoSubmitted, message }
}

export async function proctorObjectSnapshot(attemptId, blobOrFile) {
  // IMPORTANT: backend expects field "frame"
  const form = new FormData();
  form.append("frame", blobOrFile, "frame.jpg");
  const { data } = await client.post(
    `/api/student/attempts/${attemptId}/proctor/object-snapshot`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data; // { ok, warningAdded, autoSubmitted, message }
}

export async function reportClientEvent(attemptId, { type, message }) {
  const { data } = await client.post(
    `/api/student/attempts/${attemptId}/proctor/event`,
    { type, message }
  );
  return data; // { ok, warningAdded, autoSubmitted, message }
}
// src/api/exam.js
export async function proctorMultiFace(attemptId, blob) {
  const fd = new FormData();
  fd.append("frame", blob, "frame.jpg"); // <-- must be "frame"
  const { data } = await client.post(`/api/exam/attempts/${attemptId}/proctor/multi-face`, fd, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data; // { ok, warningAdded, autoSubmitted, message }
}
async function enrollFace(attemptId, frameBlob, opts = {}) {
  const form = new FormData();
  form.append("attempt_id", String(attemptId));
  form.append("selfie", frameBlob, "selfie.jpg");
  if (opts.referenceFile) form.append("reference", opts.referenceFile, opts.referenceFile.name || "ref.jpg");
  if (opts.referenceUrl) form.append("reference_url", opts.referenceUrl);
  const res = await fetch("/ml/face/enroll", { method: "POST", body: form });
  return res.json();
}

async function verifyLiveFrame(attemptId, frameBlob) {
  const form = new FormData();
  form.append("attempt_id", String(attemptId));
  form.append("frame", frameBlob, "frame.jpg");
  const res = await fetch("/ml/face/verify_frame", { method: "POST", body: form });
  return res.json();
}

async function countFaces(frameBlob) {
  const form = new FormData();
  form.append("frame", frameBlob, "f.jpg");
  const res = await fetch("/ml/faces/count", { method: "POST", body: form });
  return res.json();
}

