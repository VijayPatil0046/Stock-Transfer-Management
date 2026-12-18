import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { Navigate } from "react-router-dom";
import { api, clearAuthToken, getAuthToken, setAuthToken, type AuthUser } from "../api";
import { LoadingState } from "../components/Shared";

interface AuthContextValue {
  user: AuthUser | null;
  loading: boolean;
  signIn(email: string, password: string): Promise<void>;
  signOut(): Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    async function initialize() {
      const token = getAuthToken();
      if (token) {
        try {
          const current = await api.currentUser();
          if (active) setUser(current);
        } catch {
          clearAuthToken();
        }
      }
      if (active) setLoading(false);
    }
    void initialize();
    const expire = () => {
      clearAuthToken();
      setUser(null);
    };
    window.addEventListener("stm:auth-expired", expire);
    return () => {
      active = false;
      window.removeEventListener("stm:auth-expired", expire);
    };
  }, []);

  async function signIn(email: string, password: string) {
    const response = await api.login({ email, password });
    setAuthToken(response.token);
    setUser(response.user);
  }

  async function signOut() {
    try {
      if (getAuthToken()) await api.logout();
    } finally {
      clearAuthToken();
      setUser(null);
    }
  }

  const value = useMemo(
    () => ({ user, loading, signIn, signOut }),
    [user, loading],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used within AuthProvider");
  return context;
}

export function RequireAuth({ children, adminOnly = false }: { children: ReactNode; adminOnly?: boolean }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingState label="Checking your session…" />;
  if (!user) return <Navigate to="/login" replace />;
  if (adminOnly && user.role !== "ADMIN") return <Navigate to="/my-warehouse" replace />;
  return children;
}

export function PublicOnly({ children }: { children: ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingState label="Checking your session…" />;
  if (user) return <Navigate to="/" replace />;
  return children;
}
