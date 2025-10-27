import client from "./client";

export async function fetchUpcoming() {
  const { data } = await client.get(`/api/student/upcoming?ts=${Date.now()}`);
  return data; // { tests: [...] }
}

export async function verifyFace(testId, file) {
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
