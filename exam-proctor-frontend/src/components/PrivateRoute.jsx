import { useEffect, useState } from "react";
import { Navigate } from "react-router-dom";
import client from "../api/client";
import { useAuth } from "../context/AuthContext";

export default function PrivateRoute({ children, roles }) {
  const { token } = useAuth();
  const [state, setState] = useState({ loading: true, allow: false });

  useEffect(() => {
    let cancelled = false;
    (async () => {
      if (!token) { if (!cancelled) setState({ loading:false, allow:false }); return; }
      try {
        const { data } = await client.get(`/api/auth/me?ts=${Date.now()}`);
        const meRoles = data.roles || [];
        const ok = !roles?.length || roles.some(r => meRoles.includes(r));
        if (!cancelled) setState({ loading:false, allow:ok });
      } catch {
        if (!cancelled) setState({ loading:false, allow:false });
      }
    })();
    return () => { cancelled = true; };
  }, [token, roles]);

  if (state.loading) return <div className="p-6 text-white/80">Loading…</div>;
  if (!state.allow) return <Navigate to="/login" replace />;
  return children;
}
