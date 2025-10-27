import client from "./client";

/** Get all departments for the admin’s college */
export async function fetchDepartments() {
  const { data } = await client.get("/api/admin/departments");
  return data; // [{id, code, name}]
}

/** Create a department */
export async function createDepartment(payload) {
  // payload: { code, name }
  const { data } = await client.post("/api/admin/departments", payload);
  return data; // {id, code, name}
}

/** Update a department */
export async function updateDepartment(id, payload) {
  const { data } = await client.put(`/api/admin/departments/${id}`, payload);
  return data; // {id, code, name}
}

/** Delete a department */
export async function deleteDepartment(id) {
  const { data } = await client.delete(`/api/admin/departments/${id}`);
  return data; // { message: "Deleted" }
}
