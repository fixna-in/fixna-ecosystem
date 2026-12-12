import { NextResponse } from "next/server";
import { proxyToPlatformAuth } from "../../proxy";
import { isSessionIdCandidate } from "@/lib/platform-bff";

/**
 * Revoke-one-session BFF: proxies
 * `POST /api/v1/platform/auth/sessions/revoke`. The backend only revokes
 * sessions owned by the authenticated user (404 otherwise, no existence
 * leak); revoking the current session also clears the cookie server-side.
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
  const sessionId = (body as { sessionId?: unknown })?.sessionId;
  if (!isSessionIdCandidate(sessionId)) {
    return NextResponse.json(
      { ok: false, code: "VALIDATION_FAILED", errors: { sessionId: "A session id is required." } },
      { status: 400 },
    );
  }
  const cookies = request.headers.get("cookie") ?? "";
  const origin = request.headers.get("origin") ?? "";
  return proxyToPlatformAuth(
    "/api/v1/platform/auth/sessions/revoke",
    { sessionId: sessionId.trim() },
    cookies,
    origin,
  );
}
