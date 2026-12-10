import { NextResponse } from "next/server";
import { validateSignUp } from "@/lib/auth-contract";
import { proxyToPlatformAuth } from "../proxy";

/**
 * Central signup BFF: forwards to platform-api
 * (`POST /api/v1/platform/auth/signup`) and passes through the issued
 * `FIXNA_SESSION` cookie. Passwords are hashed server-side (BCrypt);
 * nothing credential-like is stored in this app.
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
  const errors = validateSignUp(body as { name: string; email: string; password: string });
  if (Object.keys(errors).length > 0) {
    return NextResponse.json({ ok: false, code: "VALIDATION_FAILED", errors }, { status: 400 });
  }
  const payload = body as { name: string; email: string; password: string; returnTo?: string };
  return proxyToPlatformAuth("/api/v1/platform/auth/signup", {
    name: payload.name.trim(),
    email: payload.email.trim(),
    password: payload.password,
    returnTo: payload.returnTo,
  });
}
