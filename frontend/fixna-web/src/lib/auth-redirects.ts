import { sanitizeReturnTo } from "@fixna/auth-client/return-to";

/**
 * Post-authentication redirect rules for the corporate site.
 *
 * - An explicit, validated `returnTo` (same-origin path or trusted
 *   `*.fixna.in` URL — the backend re-validates server-side) always wins.
 *   This preserves product deep-links and the contact-gate return flow.
 * - Without one, the user lands on the authenticated portal (`/dashboard`)
 *   instead of the public homepage.
 * - A `returnTo` pointing back at /login or /signup (stale links, proxy
 *   loops) collapses to /dashboard so an authenticated user can never be
 *   bounced in a circle.
 */

export const DASHBOARD_PATH = "/dashboard";
export const LOGIN_PATH = "/login";

/** `?message=` codes understood by /login and /signup notices. */
export const AUTH_REQUIRED_MESSAGE = "auth-required";
export const SESSION_EXPIRED_MESSAGE = "session-expired";
export const SIGNED_OUT_MESSAGE = "signed-out";

/** Login URL carrying a validated in-app destination + explanatory message. */
export function loginUrlForDestination(
  destination: string,
  message: string = AUTH_REQUIRED_MESSAGE,
): string {
  const params = new URLSearchParams({ message });
  if (destination && destination !== "/") {
    params.set("returnTo", destination);
  }
  return `${LOGIN_PATH}?${params.toString()}`;
}

/** Where to send the user after a successful sign-in/sign-up. */
export function resolvePostAuthRedirect(
  rawReturnTo: string | null | undefined,
): string {
  const safe = sanitizeReturnTo(rawReturnTo);
  if (safe === "/") return DASHBOARD_PATH;
  try {
    const url = new URL(safe, "https://fixna.in");
    const path = url.pathname;
    if (
      path === LOGIN_PATH ||
      path === "/signup" ||
      path === "/api" ||
      path.startsWith("/api/")
    ) {
      return DASHBOARD_PATH;
    }
  } catch {
    return DASHBOARD_PATH;
  }
  return safe;
}

/** Human-readable notice for auth-flow `?message=` codes (null = no notice). */
export function authNoticeText(message: string | null | undefined): string | null {
  switch (message) {
    case AUTH_REQUIRED_MESSAGE:
      return "Please sign in to access your Fixna dashboard. After signing in you will be taken to the page you requested.";
    case SESSION_EXPIRED_MESSAGE:
      return "Your session has expired. Please sign in again to continue.";
    case SIGNED_OUT_MESSAGE:
      return "You have been signed out. See you again soon.";
    default:
      return null;
  }
}
