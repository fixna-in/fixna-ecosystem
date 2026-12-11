import { NextResponse } from "next/server";
import { validateSignIn } from "@/lib/auth-contract";
import { proxyToPlatformAuth } from "../proxy";

/**
 * Central login BFF: validates input, forwards to platform-api
 * (`POST /api/v1/platform/auth/login`), and passes through the server-issued
 * `FIXNA_SESSION` cookie so the corporate site shares the ecosystem SSO
 * session. The backend is the source of truth — no local user store.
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
  const errors = validateSignIn(body as { email: string; password: string });
  if (Object.keys(errors).length > 0) {
    return NextResponse.json({ ok: false, code: "VALIDATION_FAILED", errors }, { status: 400 });
  }
  const payload = body as { email: string; password: string; returnTo?: string };
  return proxyToPlatformAuth("/api/v1/platform/auth/login", {
    email: payload.email.trim(),
    password: payload.password,
    returnTo: payload.returnTo,
  });
}
