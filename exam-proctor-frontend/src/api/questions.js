import client from "./client";

// ===== Questions =====
export async function fetchQuestions(testId) {
  const { data } = await client.get(`/api/admin/tests/${testId}/questions`);
  return data; // [{id, testId, text, marks, orderIndex, correctIndex, options:[]}]
}

export async function createQuestion(testId, payload) {
  // payload: { text, marks, options[], correctIndex, (optional) orderIndex }
  const { data } = await client.post(`/api/admin/tests/${testId}/questions`, payload);
  return data; // created question
}

export async function bulkCreateQuestions(testId, payload) {
  // payload: { questions: [CreateQuestionRequest, ...] }
  const { data } = await client.post(`/api/admin/tests/${testId}/questions`, payload);
  return data; // array of created
}

export async function updateQuestion(questionId, payload) {
  // payload: { text, marks, options[], correctIndex }
  const { data } = await client.put(`/api/admin/questions/${questionId}`, payload);
  return data;
}

export async function deleteQuestion(questionId) {
  const { data } = await client.delete(`/api/admin/questions/${questionId}`);
  return data; // {message:"Deleted"}
}

export async function reorderQuestions(testId, questionIdsInOrder) {
  const { data } = await client.post(`/api/admin/tests/${testId}/questions/reorder`, {
    questionIdsInOrder,
  });
  return data; // reordered list
}

// ===== Proctoring =====
export async function getProctoring(testId) {
  const { data } = await client.get(`/api/admin/tests/${testId}/proctoring`);
  return data;
}

export async function updateProctoring(testId, payload) {
  const { data } = await client.put(`/api/admin/tests/${testId}/proctoring`, payload);
  return data;
}

// src/utils/questions.js
export function buildQuestionPayload(q) {
  const options = (q.options || []).map(o => (o || "").trim()).filter(Boolean);
  if (options.length < 2) throw new Error("Need at least 2 options");
  let correctIndex = q.correctIndex ?? -1;
  if (correctIndex < 0 || correctIndex >= options.length) {
    throw new Error("Correct option index out of range");
  }
  return {
    text: (q.text || "").trim(),
    marks: Number.isFinite(q.marks) ? Math.max(1, Math.floor(q.marks)) : 1,
    options,
    correctIndex
  };
}
