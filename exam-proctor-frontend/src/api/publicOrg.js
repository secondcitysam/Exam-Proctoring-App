import client from "./client";

export async function fetchColleges() {
  const { data } = await client.get("/api/public/colleges");
  return data;
}

export async function fetchDepartmentsByCollege(collegeId) {
  const { data } = await client.get(`/api/public/colleges/${collegeId}/departments`);
  return data;
}
