import { NextResponse } from "next/server";

/**
 * Shared BFF proxy for the central auth routes.
 *
 * Forwards the browser request to `platform-api` (server-to-server) and
 * passes through the `Set-Cookie` header, so the HttpOnly `FIXNA_SESSION`
 * cookie issued for `.fixna.in` lands on the browser directly. The cookie
 * token itself is never exposed to client JavaScript.
 */
export function platformApiOrigin(): string {
  return (process.env.FIXNA_API_ORIGIN ?? "http://localhost:8080").replace(/\/+$/, "");
}

export async function proxyToPlatformAuth(
  path: string,
  payload: Record<string, unknown>,
  incomingCookies?: string | null,
  incomingOrigin?: string | null,
): Promise<NextResponse> {
  let upstream: Response;
  try {
    upstream = await fetch(`${platformApiOrigin()}${path}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
        ...(incomingCookies ? { Cookie: incomingCookies } : {}),
        // Forward the browser Origin so platform-api's CookieCsrfFilter
        // validates the real caller origin on cookie-authenticated mutations.
        ...(incomingOrigin ? { Origin: incomingOrigin } : {}),
      },
      body: JSON.stringify(payload),
      cache: "no-store",
    });
  } catch {
    return NextResponse.json(
      { ok: false, code: "AUTH_UNAVAILABLE", errors: { form: "Authentication service unavailable. Please try again shortly." } },
      { status: 503 },
    );
  }

  const text = await upstream.text();
  let data: Record<string, unknown> = {};
  try {
    data = text ? (JSON.parse(text) as Record<string, unknown>) : {};
  } catch {
    data = {};
  }

  const response = NextResponse.json(data, { status: upstream.status });
  // getSetCookie(): headers.get("set-cookie") collapses/combines multiple
  // cookies and can corrupt Expires attributes — append each verbatim.
  const setCookies =
    typeof (upstream.headers as { getSetCookie?: () => string[] }).getSetCookie === "function"
      ? (upstream.headers as { getSetCookie: () => string[] }).getSetCookie()
      : [];
  if (setCookies.length > 0) {
    for (const value of setCookies) response.headers.append("set-cookie", value);
  } else {
    const combined = upstream.headers.get("set-cookie");
    if (combined) response.headers.set("set-cookie", combined);
  }
  return response;
}
