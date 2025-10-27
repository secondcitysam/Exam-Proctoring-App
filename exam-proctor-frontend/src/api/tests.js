import client from "./client";

/** List tests. Optional filter by subjectId */
export async function fetchTests(subjectId) {
  const url = subjectId
    ? `/api/admin/tests?subjectId=${subjectId}`
    : `/api/admin/tests`;
  const { data } = await client.get(url);
  return data; // [{id, subjectId, testCode, name, startTime, durationMinutes, passingMarks}]
}

/** Create test */
export async function createTest(payload) {
  // payload: { subjectId, testCode, name, startTime, durationMinutes, passingMarks }
  const { data } = await client.post("/api/admin/tests", payload);
  return data;
}

/** Update test (without changing testCode or subjectId) */
export async function updateTest(id, payload) {
  // payload: { name, startTime, durationMinutes, passingMarks }
  const { data } = await client.put(`/api/admin/tests/${id}`, payload);
  return data;
}

/** Delete test */
export async function deleteTest(id) {
  const { data } = await client.delete(`/api/admin/tests/${id}`);
  return data; // {message:"Deleted"}
}


export async function getTestMeta(testId) {
  const { data } = await client.get(`/api/admin/tests/${testId}/meta`);
  return data; // { questionsLocked, questionCount }
}

export async function finalizeTest(testId) {
  const { data } = await client.post(`/api/admin/tests/${testId}/finalize`);
  return data; // { questionsLocked: true, questionCount: n }
}

export async function unfinalizeTest(testId) {
  const { data } = await client.post(`/api/admin/tests/${testId}/unfinalize`);
  return data; // { questionsLocked: false, questionCount: n }
}

export async function validateTest(testId) {
  const { data } = await client.get(`/api/admin/tests/${testId}/validate`);
  return data; // { ok, questionCount, totalMarks, passingMarks, issues:[{type,message}] }
}