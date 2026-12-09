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
    return null;
  },

  async signOut(): Promise<void> {},

  async signInWithGoogle() {
    try {
      const res = await fetch("/api/auth/google");
      const data = await res.json();
      if (!res.ok) {
        return { ok: false, code: data.code ?? "OAUTH_NOT_CONFIGURED", message: data.message ?? "Google Sign-In is not available." };
      }
      return { ok: true };
    } catch {
      window.location.href = "/api/auth/google";
      return { ok: true };
    }
  },
};

export const authClient = apiAuthClient;

export type { AuthClient, AuthResult, AuthUser, SignInInput, SignUpInput } from "./auth-contract";
export { validateSignIn, validateSignUp, hasErrors } from "./auth-contract";
