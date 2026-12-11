import { NextResponse } from "next/server";
import { proxyToPlatformAuth, platformApiOrigin } from "../proxy";

/**
 * Global logout BFF: forwards the browser's FIXNA_SESSION cookie to
 * platform-api, which revokes the session server-side before clearing the
 * cookie. The cleared cookie is passed through to the browser.
 */
export async function POST(request: Request) {
  const cookies = request.headers.get("cookie") ?? "";
  const origin = request.headers.get("origin") ?? "";
  try {
    const upstream = await fetch(`${platformApiOrigin()}/api/v1/platform/auth/logout`, {
      method: "POST",
      headers: {
        Cookie: cookies,
        Accept: "application/json",
        // CookieCsrfFilter requires the real browser Origin on cookie mutations.
        ...(origin ? { Origin: origin } : {}),
      },
      cache: "no-store",
    });
    const response = NextResponse.json({ ok: true }, { status: upstream.status === 204 ? 200 : upstream.status });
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
  } catch {
    return proxyToPlatformAuth("/api/v1/platform/auth/logout", {}, cookies, origin);
  }
}
