import client from "./client";

/** List subjects. Optional filter by departmentId */
export async function fetchSubjects(departmentId) {
  const url = departmentId
    ? `/api/admin/subjects?departmentId=${departmentId}`
    : `/api/admin/subjects`;
  const { data } = await client.get(url);
  return data; // [{id, departmentId, courseCode, name}]
}

/** Create subject: { departmentId, courseCode, name } */
export async function createSubject(payload) {
  const { data } = await client.post("/api/admin/subjects", payload);
  return data; // {id, departmentId, courseCode, name}
}

/** Update subject: { courseCode, name } */
export async function updateSubject(id, payload) {
  const { data } = await client.put(`/api/admin/subjects/${id}`, payload);
  return data; // {id, departmentId, courseCode, name}
}

/** Delete subject */
export async function deleteSubject(id) {
  const { data } = await client.delete(`/api/admin/subjects/${id}`);
  return data; // {message:"Deleted"}
}
