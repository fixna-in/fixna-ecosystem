import { NextResponse } from "next/server";
import { proxyToPlatformAuth } from "../proxy";

/**
 * Google sign-in BFF. The browser obtains a Google ID token from the
 * existing OAuth application (Google Identity Services) and posts it here;
 * platform-api verifies it against Google JWKS and mints the central
 * session. This route no longer fabricates a redirect.
 */
export async function POST(request: Request) {
  let body: unknown;
  try {
    body = await request.json();
  } catch {
    return NextResponse.json(
      { ok: false, code: "INVALID_JSON", message: "Request body must be valid JSON." },
      { status: 400 },
    );
  }
  const payload = body as { credential?: string; returnTo?: string };
  if (!payload.credential) {
    return NextResponse.json(
      { ok: false, code: "GOOGLE_AUTH_FAILED", errors: { form: "Google sign-in failed. Please try again." } },
      { status: 401 },
    );
  }
  return proxyToPlatformAuth("/api/v1/platform/auth/google", {
    credential: payload.credential,
    returnTo: payload.returnTo,
  });
}
