/**
 * Central Fixna SSO helpers (shared pattern across product webs).
 *
 * Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunks 6–7): the only staff
 * and portal credential is the HttpOnly `FIXNA_SESSION` cookie issued by
 * platform-api for `.fixna.in`. There are no consulting-module Bearer tokens
 * — product authorization is resolved server-side per request from the
 * central entitlement (portal additionally re-validates the client scope).
 * Global logout revokes the central session server-side.
 *
 * Env: NEXT_PUBLIC_PLATFORM_API_ORIGIN overrides derivation from
 * NEXT_PUBLIC_API_BASE_URL; NEXT_PUBLIC_CENTRAL_LOGIN_ORIGIN defaults to
 * https://fixna.in.
 */
import { FixnaAuthClient } from "@fixna/auth-client";

export function platformApiOrigin(apiBaseUrl: string): string {
  const override = process.env.NEXT_PUBLIC_PLATFORM_API_ORIGIN;
  if (override) return override.replace(/\/+$/, "");
  try {
    return new URL(apiBaseUrl).origin;
  } catch {
    return "http://localhost:8080";
  }
}

/** Central login URL carrying a validated returnTo (backend re-validates). */
export function centralLoginUrl(returnTo?: string): string {
  const origin = (process.env.NEXT_PUBLIC_CENTRAL_LOGIN_ORIGIN ?? "https://fixna.in").replace(/\/+$/, "");
  if (returnTo) {
    return `${origin}/login?returnTo=${encodeURIComponent(returnTo)}`;
  }
  return `${origin}/login`;
}

/** Shared central-auth client instance for this product. */
export function createCentralAuthClient(apiBaseUrl: string): FixnaAuthClient {
  return new FixnaAuthClient({
    apiOrigin: platformApiOrigin(apiBaseUrl),
    product: "CONSULTING",
  });
}

/**
 * Global logout: revokes the central FIXNA_SESSION server-side (all
 * products reject it afterwards) and broadcasts to other tabs. Best-effort:
 * the server-side revocation is retried on next navigation if it fails.
 */
export async function globalLogout(apiBaseUrl: string): Promise<void> {
  try {
    await createCentralAuthClient(apiBaseUrl).logout();
  } catch {
    /* best effort — server revocation retried on next navigation */
  }
  if (typeof BroadcastChannel !== "undefined") {
    const channel = new BroadcastChannel("fixna-auth");
    channel.postMessage("logout");
    channel.close();
  }
}
