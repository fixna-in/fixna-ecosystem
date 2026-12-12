import { NextResponse } from "next/server";
import { platformApiOrigin } from "../../../../auth/proxy";
import { sanitizeProductCodeParam } from "@/lib/platform-bff";

/**
 * Per-user product access BFF: proxies
 * `GET /api/v1/platform/products/{code}/access` with the browser's
 * `FIXNA_SESSION` cookie. The backend computes the authoritative access
 * state (ACTIVE / DISCOVERY_ONLY / …) from the central identity — the
 * portal never derives entitlements client-side beyond presenting this.
 */
export async function GET(
  request: Request,
  context: { params: Promise<{ code: string }> },
) {
  const { code } = await context.params;
  const productCode = sanitizeProductCodeParam(code);
  if (!productCode) {
    return NextResponse.json(
      { ok: false, code: "UNKNOWN_PRODUCT", message: "Unknown product." },
      { status: 404 },
    );
  }
  const cookies = request.headers.get("cookie") ?? "";
  try {
    const upstream = await fetch(
      `${platformApiOrigin()}/api/v1/platform/products/${productCode}/access`,
      {
        headers: { Cookie: cookies, Accept: "application/json" },
        cache: "no-store",
      },
    );
    const text = await upstream.text();
    let data: Record<string, unknown> = {};
    try {
      data = text ? (JSON.parse(text) as Record<string, unknown>) : {};
    } catch {
      data = {};
    }
    return NextResponse.json(data, { status: upstream.status });
  } catch {
    return NextResponse.json(
      { ok: false, code: "AUTH_UNAVAILABLE", message: "Authentication service unavailable." },
      { status: 503 },
    );
  }
}
