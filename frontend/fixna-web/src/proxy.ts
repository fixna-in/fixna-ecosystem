import { NextResponse, type NextRequest } from "next/server";
import { SESSION_EXPIRED_MESSAGE } from "@/lib/auth-redirects";

/**
 * Edge route guard for the authenticated portal (Next 16 `proxy` convention).
 *
 * This is only the first line of defense: lacking a `FIXNA_SESSION` cookie
 * redirects to /login with `returnTo` preserving the requested portal
 * page. The dashboard server layout then validates the session against
 * the central identity (`/me`), the client provider re-probes on mount,
 * and every protected backend resource enforces authorization server-side.
 * The cookie value itself is never read or logged here — presence only.
 */
export function proxy(request: NextRequest) {
  const { pathname, search } = request.nextUrl;
  const hasSessionCookie = request.cookies.has("FIXNA_SESSION");

  if (hasSessionCookie) {
    return NextResponse.next();
  }

  const destination = `${pathname}${search}`;
  const url = request.nextUrl.clone();
  url.pathname = "/login";
  url.search = new URLSearchParams({
    returnTo: destination,
    message: SESSION_EXPIRED_MESSAGE,
  }).toString();
  return NextResponse.redirect(url);
}

export const config = {
  matcher: ["/dashboard", "/dashboard/:path*"],
};
