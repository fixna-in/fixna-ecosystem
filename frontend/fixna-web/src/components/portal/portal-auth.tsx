"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { usePathname, useRouter } from "next/navigation";
import { broadcastLogout, watchAuthState } from "@fixna/auth-client";
import { invalidateSessionCache } from "@/lib/contact-access";
import {
  fetchMe,
  signOut,
  type MeResponse,
} from "@/lib/portal-api";
import {
  LOGIN_PATH,
  SESSION_EXPIRED_MESSAGE,
  SIGNED_OUT_MESSAGE,
  loginUrlForDestination,
} from "@/lib/auth-redirects";

export type PortalAuthState = "loading" | "ready" | "error";

interface PortalAuthContextValue {
  state: PortalAuthState;
  me: MeResponse | null;
  /** Re-probe `/me` (e.g. after tenant creation). */
  refresh: () => Promise<void>;
  /** Server-side global logout, then redirect to /login with feedback. */
  logout: () => Promise<void>;
}

const PortalAuthContext = createContext<PortalAuthContextValue | undefined>(undefined);

/** Current in-app path (pathname + query) for returnTo preservation. */
function useCurrentPath(): string {
  const pathname = usePathname() ?? "/dashboard";
  const [search, setSearch] = useState("");
  useEffect(() => {
    setSearch(window.location.search);
    const onPop = () => setSearch(window.location.search);
    window.addEventListener("popstate", onPop);
    return () => window.removeEventListener("popstate", onPop);
  }, [pathname]);
  return `${pathname}${search}`;
}

/**
 * Portal session provider.
 *
 * Loads the central identity via the BFF `/api/auth/me` (the HttpOnly
 * `FIXNA_SESSION` cookie is the credential; nothing token-like is stored).
 * A 401 means unauthenticated/expired → redirect to /login with `returnTo`
 * preserving the requested destination. A network/5xx failure shows an
 * explicit error state instead of logging the user out spuriously.
 *
 * Cross-tab: a logout broadcast from any Fixna tab drops this tab back to
 * the login page (the server-side revocation already rejects its calls).
 */
export function PortalAuthProvider({ children }: { children: ReactNode }) {
  const router = useRouter();
  const currentPath = useCurrentPath();
  const currentPathRef = useRef(currentPath);
  currentPathRef.current = currentPath;

  const [state, setState] = useState<PortalAuthState>("loading");
  const [me, setMe] = useState<MeResponse | null>(null);

  const redirectToLogin = useCallback(
    (message: string) => {
      const destination = currentPathRef.current || "/dashboard";
      router.replace(loginUrlForDestination(destination, message));
    },
    [router],
  );

  const refresh = useCallback(async () => {
    try {
      const data = await fetchMe();
      if (!data?.user) throw new Error("empty-me");
      setMe(data);
      setState("ready");
    } catch (err) {
      const status = (err as { status?: number })?.status;
      if (status === 401) {
        redirectToLogin(SESSION_EXPIRED_MESSAGE);
        return;
      }
      // Transient failure (network/5xx): keep any already-loaded identity so
      // a background refresh cannot blank the portal into an error screen.
      setMe((prev) => {
        if (prev) return prev;
        setState("error");
        return prev;
      });
    }
  }, [redirectToLogin]);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const data = await fetchMe();
        if (cancelled) return;
        if (!data?.user) {
          redirectToLogin(SESSION_EXPIRED_MESSAGE);
          return;
        }
        setMe(data);
        setState("ready");
      } catch (err) {
        if (cancelled) return;
        const status = (err as { status?: number })?.status;
        if (status === 401) {
          redirectToLogin(SESSION_EXPIRED_MESSAGE);
        } else {
          setState("error");
        }
      }
    })();
    return () => {
      cancelled = true;
    };
    // Initial probe only; refresh()/logout drive later transitions.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    return watchAuthState(() => {
      invalidateSessionCache();
      setMe(null);
      redirectToLogin(SIGNED_OUT_MESSAGE);
    });
  }, [redirectToLogin]);

  const logout = useCallback(async () => {
    await signOut();
    invalidateSessionCache();
    broadcastLogout();
    setMe(null);
    router.replace(`${LOGIN_PATH}?message=${SIGNED_OUT_MESSAGE}`);
    router.refresh();
  }, [router]);

  const value = useMemo<PortalAuthContextValue>(
    () => ({ state, me, refresh, logout }),
    [state, me, refresh, logout],
  );

  return <PortalAuthContext.Provider value={value}>{children}</PortalAuthContext.Provider>;
}

export function usePortalAuth(): PortalAuthContextValue {
  const ctx = useContext(PortalAuthContext);
  if (!ctx) throw new Error("usePortalAuth must be used within PortalAuthProvider");
  return ctx;
}

/** First name for greetings ("Welcome back, Ada"). */
export function firstNameOf(name: string | undefined | null): string {
  const trimmed = (name ?? "").trim();
  if (!trimmed) return "there";
  return trimmed.split(/\s+/)[0];
}

/** Initials avatar text (1–2 letters, uppercase). */
export function initialsOf(name: string | undefined | null, email?: string | null): string {
  const source = (name ?? "").trim() || (email ?? "").trim();
  if (!source) return "?";
  const parts = source.split(/[\s._-]+/).filter(Boolean);
  const letters = parts.slice(0, 2).map((p) => p.charAt(0).toUpperCase());
  return letters.join("") || "?";
}

/** Locale date without time, e.g. "12 Dec 2026"; raw value on parse failure. */
export function formatAccountDate(value: string | undefined | null): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleDateString(undefined, {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

/** Locale date + time for session rows. */
export function formatDateTime(value: string | undefined | null): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString(undefined, {
    day: "numeric",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  });
}
