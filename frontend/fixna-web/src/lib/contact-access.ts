import { sanitizeReturnTo } from "@fixna/auth-client/return-to";
import { authClient } from "./auth-client";
import type { AuthUser } from "./auth-contract";

/**
 * Logged-in-only gate for the corporate contact form.
 *
 * Policy: only users with an ACTIVE central session (HttpOnly
 * `FIXNA_SESSION` cookie, probed via the BFF `/api/auth/me`) may open and
 * submit the contact form. This module is the client-side half of that
 * policy — the BFF route (`/api/contact`) and platform-api
 * (`POST /api/v1/contact`) re-enforce it server-side, so a logged-out
 * visitor gains nothing by calling the APIs directly.
 *
 * Flow: clicking any "Contact us" entry point calls
 * {@link requireSessionForContact}. With an active session the user
 * continues to `/contact`; without one they are sent to
 * `/login?returnTo=/contact&message=contact-auth-required` first, and the
 * login/signup pages show {@link CONTACT_LOGIN_MESSAGE}. After a
 * successful sign-in the existing `returnTo` handling lands the user back
 * on `/contact`.
 */

/** Message shown on the login/signup page when the user arrived from the contact gate. */
export const CONTACT_LOGIN_MESSAGE =
  "You need to log in first — only signed-in users can contact us. After signing in you will be taken to the contact form.";

/** `?message=` code understood by the login/signup pages. */
export const CONTACT_AUTH_REQUIRED_CODE = "contact-auth-required";

export const CONTACT_PATH = "/contact";

/** Login URL that returns the user to the contact form after sign-in. */
export function loginUrlForContact(): string {
  return `/login?returnTo=${encodeURIComponent(CONTACT_PATH)}&message=${CONTACT_AUTH_REQUIRED_CODE}`;
}

/** Sign-up URL that returns the user to the contact form after registration. */
export function signupUrlForContact(): string {
  return `/signup?returnTo=${encodeURIComponent(CONTACT_PATH)}&message=${CONTACT_AUTH_REQUIRED_CODE}`;
}

/**
 * True when the current `?message=` value is the contact-gate code. Kept
 * pure (no window access) so SSR/first render stay hydration-safe.
 */
export function isContactAuthRequiredMessage(value: string | null | undefined): boolean {
  return value === CONTACT_AUTH_REQUIRED_CODE;
}

/* ------------------------------------------------------------------ *
 * Session probe with a short-lived cache.
 *
 * Contact entry points live on every page (header/footer/CTAs), so probing
 * `/api/auth/me` on every click is wasteful; the result is cached for a
 * few seconds and invalidated whenever the auth client broadcasts a
 * logout on the shared `fixna-auth` channel. The server remains the
 * authority — the cache only avoids redundant probes within a page visit.
 * ------------------------------------------------------------------ */

const SESSION_CACHE_MS = 30_000;

let cachedUser: AuthUser | null | undefined;
let cachedAt = 0;
let inflight: Promise<AuthUser | null> | null = null;
let cacheListenersInstalled = false;

function installCacheInvalidation(): void {
  if (cacheListenersInstalled || typeof BroadcastChannel === "undefined") return;
  cacheListenersInstalled = true;
  const channel = new BroadcastChannel("fixna-auth");
  channel.onmessage = () => {
    cachedUser = undefined;
    cachedAt = 0;
  };
}

/** Resolves the current session user, or null when logged out / expired. */
export function getSessionCached(): Promise<AuthUser | null> {
  installCacheInvalidation();
  if (cachedUser !== undefined && Date.now() - cachedAt < SESSION_CACHE_MS) {
    return Promise.resolve(cachedUser);
  }
  inflight ??= authClient.getSession().then((user) => {
    cachedUser = user;
    cachedAt = Date.now();
    inflight = null;
    return user;
  });
  return inflight;
}

/** Drop the cached probe result (e.g. after a 401 from the contact API). */
export function invalidateSessionCache(): void {
  cachedUser = undefined;
  cachedAt = 0;
  inflight = null;
}

/**
 * Session gate for "Contact us" entry points.
 *
 * Returns true when an active session exists (the caller/link may proceed
 * to `/contact`). Otherwise navigates to the login page (with the
 * logged-in-only message and a `returnTo=/contact` so the user lands back
 * on the form after signing in) and returns false.
 */
export async function requireSessionForContact(): Promise<boolean> {
  const user = await getSessionCached();
  if (user) return true;
  window.location.assign(loginUrlForContact());
  return false;
}

/** Re-exported so contact components share the single allowlist implementation. */
export { sanitizeReturnTo };