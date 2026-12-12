import { NextResponse } from "next/server";
import { proxyToPlatformAuth } from "../../auth/proxy";
import { validateCreateTenant } from "@/lib/platform-bff";

/**
 * Product onboarding BFF: proxies `POST /api/v1/platform/tenants`, which
 * atomically creates the tenant, OWNER membership and product entitlement
 * for the authenticated central user (Scenario A). The user/tenant identity
 * is derived server-side from the session cookie — never from the body.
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
  const result = validateCreateTenant(body);
  if (!result.ok) {
    return NextResponse.json(
      { ok: false, code: "VALIDATION_FAILED", errors: result.errors },
      { status: 400 },
    );
  }
  const cookies = request.headers.get("cookie") ?? "";
  const origin = request.headers.get("origin") ?? "";
  return proxyToPlatformAuth(
    "/api/v1/platform/tenants",
    { tenantName: result.value.tenantName, productCode: result.value.productCode },
    cookies,
    origin,
  );
}
