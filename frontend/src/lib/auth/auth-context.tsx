import { createContext, useContext, useEffect, useState } from "react";
import { apiFetch } from "../api/client";
import { AuthResponse, User } from "../api/types";
import { getAccessToken, setAccessToken } from "./token-store";

type AuthContextValue = {
  user: User | null;
  accessToken: string | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, fullName: string) => Promise<void>;
  logout: () => Promise<void>;
  bootstrap: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [accessToken, setAccessTokenState] = useState<string | null>(getAccessToken());
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    void bootstrap();
  }, []);

  async function bootstrap() {
    setLoading(true);
    const token = getAccessToken();
    if (!token) {
      setUser(null);
      setAccessTokenState(null);
      setLoading(false);
      return;
    }
    try {
      const me = await apiFetch<User>("/auth/me");
      setUser(me);
      setAccessTokenState(token);
    } catch {
      setUser(null);
      setAccessToken(null);
      setAccessTokenState(null);
    } finally {
      setLoading(false);
    }
  }

  async function login(email: string, password: string) {
    const response = await apiFetch<AuthResponse>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password })
    });
    setAccessToken(response.accessToken);
    setAccessTokenState(response.accessToken);
    setUser(response.user);
  }

  async function register(email: string, password: string, fullName: string) {
    const response = await apiFetch<AuthResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password, fullName })
    });
    setAccessToken(response.accessToken);
    setAccessTokenState(response.accessToken);
    setUser(response.user);
  }

  async function logout() {
    await apiFetch<void>("/auth/logout", { method: "POST", retryOnAuth: false });
    setAccessToken(null);
    setAccessTokenState(null);
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, accessToken, loading, login, register, logout, bootstrap }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
