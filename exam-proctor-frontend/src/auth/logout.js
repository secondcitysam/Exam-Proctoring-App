export function logout(hard = true) {
  try {
    localStorage.removeItem("token");
    localStorage.removeItem("me");
    sessionStorage.clear();
  } catch {}
  if (hard) window.location.replace("/login");
}
