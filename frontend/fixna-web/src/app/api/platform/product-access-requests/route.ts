import { NextResponse } from "next/server";
import { proxyToPlatformAuth } from "../../auth/proxy";
import { validateAccessRequest } from "@/lib/platform-bff";

/**
 * Request Assistance BFF: proxies
 * `POST /api/v1/platform/product-access-requests`. The owning user is
 * derived from the central session server-side; the honeypot field is
 * forwarded verbatim so the backend can silently drop bot submissions.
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
  const result = validateAccessRequest(body);
  if (!result.ok) {
    return NextResponse.json(
      { ok: false, code: "VALIDATION_FAILED", errors: result.errors },
      { status: 400 },
    );
  }
  const cookies = request.headers.get("cookie") ?? "";
  const origin = request.headers.get("origin") ?? "";
  return proxyToPlatformAuth(
    "/api/v1/platform/product-access-requests",
    { ...result.value },
    cookies,
    origin,
  );
}
