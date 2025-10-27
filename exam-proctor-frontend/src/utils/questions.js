// src/utils/questions.js
export function buildQuestionPayload(q) {
  const options = (q.options || []).map(o => (o || "").trim()).filter(Boolean);
  if (options.length < 2) throw new Error("Need at least 2 options");
  const correctIndex = q.correctIndex ?? -1;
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
