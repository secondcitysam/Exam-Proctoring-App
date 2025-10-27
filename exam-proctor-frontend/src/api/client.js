// src/api/client.js
import axios from "axios";

const API_BASE = "http://localhost:8080";
const client = axios.create({ baseURL: API_BASE });

// attach bearer on every request unless already set
client.interceptors.request.use((config) => {
  if (!config.headers?.Authorization) {
    const token =
      localStorage.getItem("access_token") ||
      sessionStorage.getItem("access_token") ||
      localStorage.getItem("token") ||
      sessionStorage.getItem("token");
    if (token) {
      config.headers = config.headers || {};
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});


client.interceptors.response.use(
  r => r,
  (err) => {
    const status = err?.response?.status;
    const url = err?.config?.url || "";
    const hadAuth = !!err?.config?.headers?.Authorization;
    const isApi = url.startsWith("/api") || url.startsWith(API_BASE + "/api");

    return Promise.reject(err);
  }
);

export default client;
