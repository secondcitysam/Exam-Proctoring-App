import { createContext, useContext, useMemo, useState, useEffect } from "react";

const AuthCtx = createContext(null);
const TOKEN_KEY = "token";

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY));

  useEffect(() => {
    const onStorage = (e) => { if (e.key === TOKEN_KEY) setToken(e.newValue); };
    window.addEventListener("storage", onStorage);
    return () => window.removeEventListener("storage", onStorage);
  }, []);

  const login = (jwt) => { localStorage.setItem(TOKEN_KEY, jwt); setToken(jwt); };
  const logout = () => { localStorage.removeItem(TOKEN_KEY); setToken(null); };

  const value = useMemo(() => ({ token, login, logout }), [token]);
  return <AuthCtx.Provider value={value}>{children}</AuthCtx.Provider>;
}
export const useAuth = () => useContext(AuthCtx);
