import {
  createContactHandler,
  createInMemoryRateLimiter,
} from "./handler";
import { appendRowToSheet, isSheetsConfigured } from "./sheets";
import { platformApiOrigin } from "../auth/proxy";

const RATE_LIMIT = Number(process.env.CONTACT_RATE_LIMIT_PER_IP ?? 3);
const RATE_WINDOW_MS = Number(process.env.CONTACT_RATE_WINDOW_MS ?? 10 * 60 * 1000);

const consumeRateLimit = createInMemoryRateLimiter(RATE_LIMIT, RATE_WINDOW_MS);

/**
 * Logged-in-only gate for the contact form: forwards the browser's
 * FIXNA_SESSION cookie to platform-api `GET /api/v1/platform/auth/me`.
 * Only an explicit 200 counts as authenticated — 401 (no/expired session)
 * and any upstream failure are rejected (fail closed), so an auth outage
 * can never open the form to anonymous submissions.
 */
async function isAuthenticated(request: Request): Promise<boolean> {
  const cookies = request.headers.get("cookie") ?? "";
  if (!cookies.includes("FIXNA_SESSION=")) return false;
  try {
    const upstream = await fetch(`${platformApiOrigin()}/api/v1/platform/auth/me`, {
      headers: { Cookie: cookies, Accept: "application/json" },
      cache: "no-store",
    });
    return upstream.status === 200;
  } catch {
    return false;
  }
}

export const POST = createContactHandler({
  appendRow: appendRowToSheet,
  isConfigured: isSheetsConfigured,
  isAuthenticated,
  consumeRateLimit,
});
