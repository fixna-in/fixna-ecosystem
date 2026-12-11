"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  ReactNode,
} from "react";
import {
  me as meCall,
  login as loginCall,
  register as registerCall,
  type Me,
} from "@/lib/auth-api";
import { API_BASE } from "@/lib/api-client";
import { globalLogout } from "@/lib/sso";
import { watchAuthState } from "@fixna/auth-client";

type AuthState = {
  user: Me | null;
  session: Me | null;
  initialized: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (data: { email: string; password: string; firstName?: string; lastName?: string; tenantName: string }) => Promise<void>;
  logout: () => Promise<void>;
  refreshAuth: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null);
  const [initialized, setInitialized] = useState(false);

  const fetchUser = useCallback(async () => {
    try {
      const data = await meCall();
      setUser(data);
    } catch {
      setUser(null);
    } finally {
      setInitialized(true);
    }
  }, []);

  useEffect(() => {
    void fetchUser();
    const unwatch = watchAuthState(() => {
      setUser(null);
    });
    return () => {
      unwatch();
    };
  }, [fetchUser]);

  const login = async (email: string, password: string) => {
    await loginCall({ email, password });
    await fetchUser();
  };

  const register = async (data: { email: string; password: string; firstName?: string; lastName?: string; tenantName: string }) => {
    await registerCall(data);
    await fetchUser();
  };

  const logout = async () => {
    await globalLogout(API_BASE);
    setUser(null);
  };

  const refreshAuth = async () => {
    await fetchUser();
  };

  return (
    <AuthContext.Provider value={{ user, session: user, initialized, login, register, logout, refreshAuth }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within AuthProvider");
  return ctx;
}

