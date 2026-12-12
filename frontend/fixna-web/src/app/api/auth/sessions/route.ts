import { NextResponse } from "next/server";
import { platformApiOrigin } from "../proxy";

/**
 * Session list BFF: forwards the browser's FIXNA_SESSION cookie to
 * platform-api `GET /api/v1/platform/auth/sessions` (the user's own active
 * sessions; no token material is exposed by the backend view).
 */
export async function GET(request: Request) {
  const cookies = request.headers.get("cookie") ?? "";
  try {
    const upstream = await fetch(`${platformApiOrigin()}/api/v1/platform/auth/sessions`, {
      headers: { Cookie: cookies, Accept: "application/json" },
      cache: "no-store",
    });
    const text = await upstream.text();
    let data: unknown = [];
    try {
      data = text ? JSON.parse(text) : [];
    } catch {
      data = [];
    }
    return NextResponse.json(data, { status: upstream.status });
  } catch {
    return NextResponse.json(
      { ok: false, code: "AUTH_UNAVAILABLE", message: "Authentication service unavailable." },
      { status: 503 },
    );
  }
}
