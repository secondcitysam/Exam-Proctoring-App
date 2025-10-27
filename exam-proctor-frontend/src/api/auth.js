import client from "./client";

export async function getMe() {
  const { data } = await client.get("/api/auth/me");
  return data;
}

export async function studentStep2(payload) {
  const { data } = await client.post("/api/auth/register/student/step2", payload);
  return data;
}
