"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";
import {
  me as meCall,
  login as loginCall,
  register as registerCall,
  type LoginInput,
  type Me,
  type RegisterInput,
} from "@/lib/auth-api";
import { API_BASE } from "@/lib/api-client";
import { globalLogout } from "@/lib/sso";
import { watchAuthState } from "@fixna/auth-client";

/**
 * Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 6): the only credential
 * is the HttpOnly FIXNA_SESSION cookie issued by /api/v1/platform/auth/**.
 * No staff module tokens are stored or sent; product authorization is
 * resolved server-side per request from the central entitlement. Session
 * state is the consulting /me profile (central platform.users row).
 */
type AuthState = {
  session: Me | null;
  user: Me | null;
  initialized: boolean;
  login: (input: LoginInput) => Promise<void>;
  register: (input: RegisterInput) => Promise<void>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [session, setSession] = useState<Me | null>(null);
  const [initialized, setInitialized] = useState(false);

  const fetchSession = useCallback(async () => {
    try {
      setSession(await meCall());
    } catch {
      setSession(null);
    } finally {
      setInitialized(true);
    }
  }, []);

  useEffect(() => {
    void fetchSession();
    const unwatch = watchAuthState(() => {
      // Global logout from another Fixna tab: drop cached identity now;
      // the server already rejects the revoked session.
      setSession(null);
    });
    return unwatch;
  }, [fetchSession]);

  const login = useCallback(async (input: LoginInput) => {
    await loginCall(input);
    await fetchSession();
  }, [fetchSession]);

  const register = useCallback(async (input: RegisterInput) => {
    await registerCall(input);
    await fetchSession();
  }, [fetchSession]);

  const logout = useCallback(async () => {
    await globalLogout(API_BASE);
    setSession(null);
  }, []);

  const value = useMemo(
    () => ({ session, user: session, initialized, login, register, logout }),
    [session, initialized, login, register, logout],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within AuthProvider");
  return ctx;
}
