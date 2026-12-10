import type {
  AuthClient,
  AuthResult,
  AuthUser,
  SignInInput,
  SignUpInput,
} from "./auth-contract";

export const apiAuthClient: AuthClient = {
  async signIn(input: SignInInput): Promise<AuthResult> {
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(input),
      });
      const data = await res.json();
      if (!res.ok) {
        return {
          ok: false,
          errors: data.errors ?? { form: data.message ?? "Sign in failed." },
          code: data.code,
        };
      }
      return { ok: true, user: data.user };
    } catch {
      return {
        ok: false,
        errors: { form: "Network error. Please check your connection." },
        code: "NETWORK_ERROR",
      };
    }
  },

  async signUp(input: SignUpInput): Promise<AuthResult> {
    try {
      const res = await fetch("/api/auth/signup", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(input),
      });
      const data = await res.json();
      if (!res.ok) {
        return {
          ok: false,
          errors: data.errors ?? { form: data.message ?? "Registration failed." },
          code: data.code,
        };
      }
      return { ok: true, user: data.user };
    } catch {
      return {
        ok: false,
        errors: { form: "Network error. Please check your connection." },
        code: "NETWORK_ERROR",
      };
    }
  },

  async getSession(): Promise<AuthUser | null> {
    try {
      const res = await fetch("/api/auth/me", { credentials: "include" });
      if (!res.ok) return null;
      const data = await res.json();
      return (data.user as AuthUser) ?? null;
    } catch {
      return null;
    }
  },

  /** Server-side global logout via the BFF (revokes the central session). */
  async signOut(): Promise<void> {
    try {
      await fetch("/api/auth/logout", { method: "POST", credentials: "include" });
    } catch {
      /* best effort — server revocation is retried on next navigation */
    }
    if (typeof BroadcastChannel !== "undefined") {
      const channel = new BroadcastChannel("fixna-auth");
      channel.postMessage("logout");
      channel.close();
    }
  },

  /**
   * Google sign-in: loads Google Identity Services with the existing OAuth
   * client id, obtains an ID-token credential, and posts it to the BFF
   * which forwards it to platform-api for JWKS verification + session mint.
   */
  async signInWithGoogle(credential?: string) {
    if (credential) {
      try {
        const res = await fetch("/api/auth/google", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          credentials: "include",
          body: JSON.stringify({ credential }),
        });
        const data = await res.json();
        if (!res.ok) {
          return { ok: false as const, code: data.code ?? "GOOGLE_AUTH_FAILED", message: data.message ?? "Google Sign-In is not available." };
        }
        return { ok: true as const };
      } catch {
        return { ok: false as const, code: "NETWORK_ERROR", message: "Network error. Please check your connection." };
      }
    }
    const clientId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID;
    if (!clientId || typeof window === "undefined") {
      return { ok: false as const, code: "OAUTH_NOT_CONFIGURED", message: "Google Sign-In is not configured on this environment." };
    }
    return new Promise<{ ok: true } | { ok: false; code: string; message: string }>((resolve) => {
      const finish = (value: { ok: true } | { ok: false; code: string; message: string }) => resolve(value);
      const globalWindow = window as unknown as {
        google?: { accounts: { id: { initialize: (cfg: unknown) => void; prompt: () => void } } };
      };
      const renderFallback = () => finish({ ok: false, code: "GOOGLE_AUTH_FAILED", message: "Google Sign-In could not be loaded." });
      const script = document.createElement("script");
      script.src = "https://accounts.google.com/gsi/client";
      script.async = true;
      script.onload = () => {
        try {
          globalWindow.google?.accounts.id.initialize({
            client_id: clientId,
            callback: async (response: { credential?: string }) => {
              if (!response.credential) {
                finish({ ok: false, code: "GOOGLE_AUTH_FAILED", message: "Google sign-in failed." });
                return;
              }
              const res = await fetch("/api/auth/google", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: "include",
                body: JSON.stringify({ credential: response.credential }),
              });
              if (res.ok) finish({ ok: true });
              else {
                const data = (await res.json().catch(() => ({}))) as { message?: string; code?: string };
                finish({ ok: false, code: data.code ?? "GOOGLE_AUTH_FAILED", message: data.message ?? "Google sign-in failed." });
              }
            },
          });
          globalWindow.google?.accounts.id.prompt();
        } catch {
          renderFallback();
        }
      };
      script.onerror = renderFallback;
      document.head.appendChild(script);
    });
  },
};

export const authClient = apiAuthClient;

export type { AuthClient, AuthResult, AuthUser, SignInInput, SignUpInput } from "./auth-contract";
export { validateSignIn, validateSignUp, hasErrors } from "./auth-contract";
