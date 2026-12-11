import { NextResponse } from "next/server";

/**
 * Shared BFF proxy for the central auth routes.
 *
 * Forwards the browser request to `platform-api` (server-to-server) and
 * passes through the `Set-Cookie` header, so the HttpOnly `FIXNA_SESSION`
 * cookie issued for `.fixna.in` lands on the browser directly. The cookie
 * token itself is never exposed to client JavaScript.
 */
/**
 * Origin of the shared platform-api, from the FIXNA_API_ORIGIN env var
 * (server-side only; set it in the hosting environment — Vercel project env
 * vars or Dokploy runtime env). Deliberately no production default in code:
 * a wrong hard-coded host would silently break every auth call, whereas a
 * missing value fails closed and is reported in the server log.
 *
 * - Production with no FIXNA_API_ORIGIN → "" (unconfigured): the fetch
 *   throws and the BFF returns AUTH_UNAVAILABLE (503) with a log line naming
 *   the missing variable, instead of silently calling localhost — the exact
 *   failure behind the 2026-12-11 production login outage.
 * - Development with no FIXNA_API_ORIGIN → http://localhost:8080 (local
 *   docker-compose platform-api).
 * - A schemeless value (bare host) is repaired with https:// (http:// for
 *   localhost), matching hospitality-web's api-base handling, so an env-var
 *   typo cannot break login; any pasted path is dropped (origin only).
 */
const LOCAL_API_ORIGIN = "http://localhost:8080";

export function resolvePlatformApiOrigin(
  raw: string | undefined,
  nodeEnv: string | undefined = process.env.NODE_ENV,
): string {
  const fallback = nodeEnv === "production" ? "" : LOCAL_API_ORIGIN;
  const trimmed = (raw ?? "").trim().replace(/\/+$/, "");
  if (!trimmed) return fallback;
  const hasScheme = /^https?:\/\//i.test(trimmed);
  const bare = trimmed.replace(/^\/+/, "");
  if (!hasScheme && !/^[^\s/:]+(?::\d+)?(?:\/\S*)?$/.test(bare)) return fallback;
  const withScheme = hasScheme
    ? trimmed
    : /^(localhost|127\.0\.0\.1)(:\d+)?(?:\/|$)/i.test(bare)
      ? `http://${bare}`
      : `https://${bare}`;
  try {
    return new URL(withScheme).origin;
  } catch {
    return fallback;
  }
}

export function platformApiOrigin(): string {
  return resolvePlatformApiOrigin(process.env.FIXNA_API_ORIGIN);
}

export async function proxyToPlatformAuth(
  path: string,
  payload: Record<string, unknown>,
  incomingCookies?: string | null,
  incomingOrigin?: string | null,
): Promise<NextResponse> {
  const origin = platformApiOrigin();
  let upstream: Response;
  try {
    upstream = await fetch(`${origin}${path}`, {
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
  } catch (error) {
    // Origin + error name only — never log credentials, cookies, or tokens.
    // This makes an unreachable/misconfigured platform-api diagnosable from
    // hosting logs (e.g. "fetch failed" against a wrong FIXNA_API_ORIGIN).
    console.error(
      origin
        ? `[fixna-web] platform-api unreachable at ${origin}${path}: ${error instanceof Error ? error.name : "unknown error"}`
        : `[fixna-web] FIXNA_API_ORIGIN is not configured — cannot reach platform-api for ${path}. Set FIXNA_API_ORIGIN to the platform-api origin in the hosting environment.`,
    );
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
