'use client';

import { createContext, useCallback, useContext, useEffect, useState, ReactNode } from 'react';
import { watchAuthState } from '@fixna/auth-client';
import { API_BASE } from './api-base';
import { createCentralAuthClient, globalLogout } from './sso';

interface User {
  id: string;
  email: string;
  firstName: string | null;
  lastName: string | null;
}

interface AuthContextType {
  user: User | null;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => Promise<void>;
  refreshAuth: () => Promise<void>;
}

interface RegisterData {
  email: string;
  password: string;
  firstName?: string;
  lastName?: string;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

function splitName(name: string): { firstName: string | null; lastName: string | null } {
  const parts = name.trim().split(/\s+/);
  return { firstName: parts[0] ?? null, lastName: parts.length > 1 ? parts.slice(1).join(' ') : null };
}

/**
 * Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 2): the only credential
 * is the HttpOnly FIXNA_SESSION cookie issued by /api/v1/platform/auth/**.
 * No module tokens are stored or sent; product authorization is resolved
 * server-side per request from the central entitlement.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const fetchUser = useCallback(async () => {
    try {
      const me = await createCentralAuthClient(API_BASE).me();
      if (!me) {
        setUser(null);
        return;
      }
      setUser({ id: me.user.id, email: me.user.email, ...splitName(me.user.name) });
    } catch {
      // Ignore errors, user stays logged out
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchUser();
    // Global logout in any Fixna tab drops this tab's identity immediately
    // (server-side revocation already rejects the next API call).
    return watchAuthState(() => setUser(null));
  }, [fetchUser]);

  const login = async (email: string, password: string) => {
    await createCentralAuthClient(API_BASE).login(email, password);
    await fetchUser();
  };

  const register = async (data: RegisterData) => {
    const name = [data.firstName, data.lastName].filter(Boolean).join(' ') || 'User';
    await createCentralAuthClient(API_BASE).signup(name, data.email, data.password);
    await fetchUser();
  };

  const logout = async () => {
    // Global logout: revoke the central FIXNA_SESSION server-side first so
    // every Fixna product rejects it.
    await globalLogout(API_BASE);
    setUser(null);
  };

  const refreshAuth = async () => {
    // Cookie sessions are not refreshed client-side; re-probe identity.
    await fetchUser();
  };

  return (
    <AuthContext.Provider value={{ user, isLoading, login, register, logout, refreshAuth }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
