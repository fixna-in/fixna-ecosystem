import type {
  AuthClient,
  AuthResult,
  AuthUser,
  SignInInput,
  SignUpInput,
} from "./auth-contract";

/* ------------------------------------------------------------------ *
 * Google Identity Services (GIS) — singleton loader + popup flow.
 * Loaded/initialized ONCE per page load; repeated clicks reuse it.
 * ------------------------------------------------------------------ */

type GoogleAuthResult = { ok: true } | { ok: false; code: string; message: string };

type GoogleAccountsId = {
  initialize: (config: {
    client_id: string;
    callback: (response: { credential?: string }) => void;
    ux_mode?: "popup" | "redirect";
    auto_select?: boolean;
    cancel_on_tap_outside?: boolean;
  }) => void;
  prompt: (listener?: (notification: {
    isNotDisplayed?: () => boolean;
    isSkippedMoment?: () => boolean;
    isDismissedMoment?: () => boolean;
    getNotDisplayedReason?: () => string;
    getSkippedReason?: () => string;
    getDismissedReason?: () => string;
  }) => void) => void;
  renderButton: (parent: HTMLElement, options: Record<string, unknown>) => void;
  disableAutoSelect?: () => void;
};

type GoogleGlobal = { accounts: { id: GoogleAccountsId } };

async function exchangeGoogleCredential(credential: string): Promise<GoogleAuthResult> {
  try {
    const res = await fetch("/api/auth/google", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      credentials: "include",
      body: JSON.stringify({ credential }),
    });
    const data = (await res.json().catch(() => ({}))) as { code?: string; message?: string };
    if (!res.ok) {
      return { ok: false, code: data.code ?? "GOOGLE_AUTH_FAILED", message: data.message ?? "Google sign-in failed. Please try again." };
    }
    return { ok: true };
  } catch {
    return { ok: false, code: "NETWORK_ERROR", message: "Network error. Please check your connection." };
  }
}

let googleIdPromise: Promise<{ openAccountChooser: () => Promise<GoogleAuthResult> }> | null = null;

function loadGoogleIdentityServices(
  clientId: string,
): Promise<{ openAccountChooser: () => Promise<GoogleAuthResult> }> {
  if (googleIdPromise) return googleIdPromise;

  googleIdPromise = new Promise((resolve, reject) => {
    const win = window as unknown as { google?: GoogleGlobal; __fixnaGooglePending?: ((r: GoogleAuthResult) => void) | null };

    win.__fixnaGooglePending = null;

    const handleCredential = async (credential?: string) => {
      const pending = win.__fixnaGooglePending;
      win.__fixnaGooglePending = null;
      if (!pending) return;
      if (!credential) {
        pending({ ok: false, code: "GOOGLE_AUTH_FAILED", message: "Google sign-in failed. Please try again." });
        return;
      }
      pending(await exchangeGoogleCredential(credential));
    };

    const setup = () => {
      const googleId = win.google?.accounts.id;
      if (!googleId) {
        reject(new Error("Google Identity Services unavailable"));
        return;
      }
      googleId.initialize({
        client_id: clientId,
        callback: (response) => {
          void handleCredential(response.credential);
        },
        ux_mode: "popup",
        auto_select: false,
        cancel_on_tap_outside: true,
      });

      // Hidden node hosting Google's own rendered button; clicking it opens
      // the full account-chooser popup (the Nitmonk behaviour).
      const host = document.createElement("div");
      host.setAttribute("aria-hidden", "true");
      host.style.cssText = "position:absolute;left:-9999px;top:-9999px;width:1px;height:1px;overflow:hidden;";
      document.body.appendChild(host);
      googleId.renderButton(host, { type: "standard", theme: "outline", size: "large", text: "continue_with" });
      const renderedButton = host.querySelector<HTMLElement>("button, [role='button']");

      resolve({
        openAccountChooser: () =>
          new Promise<GoogleAuthResult>((chooserResolve) => {
            let settled = false;
            // Settle exactly once: credential callback, fallback errors, and
            // the safety timeout below all converge here. Without a settle
            // path for the rendered-button popup (close/error), the promise
            // never resolves and the login page stays in its loading state
            // (Google button "Connecting…", email form disabled) until reload.
            const settle = (result: GoogleAuthResult) => {
              if (settled) return;
              settled = true;
              window.clearTimeout(timeoutId);
              if (win.__fixnaGooglePending === settle) {
                win.__fixnaGooglePending = null;
              }
              chooserResolve(result);
            };
            win.__fixnaGooglePending = settle;
            // Safety net: if neither the credential callback nor a prompt
            // moment settles the flow (popup closed/blocked, FedCM stall),
            // resolve as a failure after 60s instead of hanging forever.
            const timeoutId = window.setTimeout(() => {
              settle({
                ok: false,
                code: "GOOGLE_AUTH_TIMEOUT",
                message: "Google sign-in timed out. Please try again.",
              });
            }, 60_000);
            const openRenderedChooser = () => {
              if (!renderedButton) {
                settle({
                  ok: false,
                  code: "GOOGLE_AUTH_FAILED",
                  message: "Google sign-in could not be started. Please try again.",
                });
                return;
              }
              // Clicking Google's button opens its account-chooser popup.
              // If the user closes that popup (or Google errors it, e.g.
              // 401 invalid_client from an unregistered origin), no
              // credential callback fires — so also listen for the moment
              // and settle as cancelled. The 60s timeout is the backstop.
              googleId.prompt((notification) => {
                const reason =
                  notification?.getDismissedReason?.() ??
                  notification?.getNotDisplayedReason?.() ??
                  notification?.getSkippedReason?.() ??
                  "unknown";
                // eslint-disable-next-line no-console
                console.warn(`[fixna-web] Google prompt moment: ${reason}`);
                settle({
                  ok: false,
                  code: "GOOGLE_AUTH_CANCELLED",
                  message: "Google sign-in was cancelled. Please try again.",
                });
              });
              renderedButton.click();
            };
            try {
              googleId.prompt((notification) => {
                // Structured diagnostics (Google logs the precise reason — e.g.
                // origin_mismatch / invalid_client — in the browser console,
                // while the popup itself only shows "flowName=GeneralOAuthFlow").
                const reason =
                  notification?.getNotDisplayedReason?.() ??
                  notification?.getSkippedReason?.() ??
                  notification?.getDismissedReason?.() ??
                  "unknown";
                // eslint-disable-next-line no-console
                console.warn(`[fixna-web] Google prompt moment: ${reason}`);
                const suppressed =
                  (typeof notification?.isNotDisplayed === "function" && notification.isNotDisplayed()) ||
                  (typeof notification?.isSkippedMoment === "function" && notification.isSkippedMoment());
                if (suppressed) {
                  // One Tap suppressed (recent sign-out, cooldown, FedCM):
                  // fall back to the rendered-button account chooser popup.
                  openRenderedChooser();
                }
              });
            } catch {
              openRenderedChooser();
            }
          }),
      });
    };

    if (win.google?.accounts.id) {
      setup();
      return;
    }
    const script = document.createElement("script");
    script.src = "https://accounts.google.com/gsi/client";
    script.async = true;
    script.onload = setup;
    script.onerror = () => reject(new Error("Failed to load Google Identity Services"));
    document.head.appendChild(script);
  });

  // Allow a retry after a transient load failure instead of caching rejection.
  googleIdPromise.catch(() => {
    googleIdPromise = null;
  });

  return googleIdPromise;
}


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
   * Google sign-in (Gmail), Nitmonk-style: Google Identity Services is loaded
   * and initialized ONCE (popup mode); each click opens Google's account-
   * chooser popup (`Choose an account … to continue to …`), the returned ID
   * token is posted to the BFF, which forwards it to platform-api for JWKS
   * verification + central session mint. Falls back to a rendered GIS button
   * click when One Tap `prompt()` is suppressed by the browser.
   */
  async signInWithGoogle(credential?: string) {
    if (credential) {
      return exchangeGoogleCredential(credential);
    }
    const clientId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID?.trim();
    if (!clientId || typeof window === "undefined") {
      return {
        ok: false as const,
        code: "OAUTH_NOT_CONFIGURED",
        message:
          "Google sign-in is not configured on this environment. Set NEXT_PUBLIC_GOOGLE_CLIENT_ID (see frontend/fixna-web/.env.example) and restart.",
      };
    }
    try {
      const googleId = await loadGoogleIdentityServices(clientId);
      return await googleId.openAccountChooser();
    } catch {
      return { ok: false as const, code: "GOOGLE_AUTH_FAILED" as const, message: "Google sign-in could not be started. Please try again." };
    }
  },
};

export const authClient = apiAuthClient;

export type { AuthClient, AuthResult, AuthUser, SignInInput, SignUpInput } from "./auth-contract";
export { validateSignIn, validateSignUp, hasErrors } from "./auth-contract";
