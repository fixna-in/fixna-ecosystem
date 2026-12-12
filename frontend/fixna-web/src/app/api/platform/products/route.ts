import { NextResponse } from "next/server";
import { platformApiOrigin } from "../../auth/proxy";

/**
 * Product registry BFF: proxies the public discovery list
 * (`GET /api/v1/platform/products`) so the portal can render real
 * taglines/descriptions/URLs from the central registry. Display fields
 * only — access state is enforced by the `/{code}/access` route.
 */
export async function GET() {
  try {
    const upstream = await fetch(`${platformApiOrigin()}/api/v1/platform/products`, {
      headers: { Accept: "application/json" },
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
      { ok: false, code: "AUTH_UNAVAILABLE", message: "Product directory unavailable." },
      { status: 503 },
    );
  }
}
