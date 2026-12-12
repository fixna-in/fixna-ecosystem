import { NextResponse } from "next/server";
import { platformApiOrigin } from "../proxy";

/**
 * Logout-all BFF: forwards the browser's FIXNA_SESSION cookie to
 * platform-api `POST /api/v1/platform/auth/logout-all`, which revokes every
 * session of the user (all devices) server-side before clearing the cookie.
 * Mirrors the single-logout route's Set-Cookie pass-through.
 */
export async function POST(request: Request) {
  const cookies = request.headers.get("cookie") ?? "";
  const origin = request.headers.get("origin") ?? "";
  try {
    const upstream = await fetch(`${platformApiOrigin()}/api/v1/platform/auth/logout-all`, {
      method: "POST",
      headers: {
        Cookie: cookies,
        Accept: "application/json",
        ...(origin ? { Origin: origin } : {}),
      },
      cache: "no-store",
    });
    const response = NextResponse.json(
      { ok: true },
      { status: upstream.status === 204 ? 200 : upstream.status },
    );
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
    return NextResponse.json(
      { ok: false, code: "AUTH_UNAVAILABLE", message: "Authentication service unavailable." },
      { status: 503 },
    );
  }
}
