/**
 * Validation helpers for the portal BFF routes that proxy to platform-api.
 *
 * Kept pure (no `next/server` imports) so they can be unit-tested directly.
 * The backend re-validates everything; these checks exist to reject
 * malformed input early with field-level errors instead of proxying junk.
 */

/** Product codes that appear in the authenticated portal (registry codes). */
export const PORTAL_PRODUCT_CODES = [
  "LOCALBOOST",
  "CONSULTING",
  "WEBSITE_AUDIT",
  "INVOICE_ASSISTANT",
  "HOSPITALITY",
] as const;

export type PortalProductCode = (typeof PORTAL_PRODUCT_CODES)[number];

const PORTAL_PRODUCT_CODE_SET = new Set<string>(PORTAL_PRODUCT_CODES);

export function isPortalProductCode(value: unknown): value is PortalProductCode {
  return typeof value === "string" && PORTAL_PRODUCT_CODE_SET.has(value);
}

/** Normalises a route param to a portal product code, or null when unknown. */
export function sanitizeProductCodeParam(
  value: string | undefined | null,
): PortalProductCode | null {
  if (!value) return null;
  let decoded = value;
  try {
    decoded = decodeURIComponent(value);
  } catch {
    return null;
  }
  const candidate = decoded.trim().toUpperCase();
  return isPortalProductCode(candidate) ? candidate : null;
}

/** Request types accepted by `POST /platform/product-access-requests` (V6 check constraint). */
export const ACCESS_REQUEST_TYPES = [
  "PRODUCT_ONBOARDING",
  "PRODUCT_ACCESS",
  "PRODUCT_INFORMATION",
  "PRICING_ENQUIRY",
  "TECHNICAL_ASSISTANCE",
  "OTHER",
] as const;

const ACCESS_REQUEST_TYPE_SET = new Set<string>(ACCESS_REQUEST_TYPES);

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

export type CreateTenantInput = { tenantName: string; productCode: PortalProductCode };
export type AccessRequestInput = {
  productCode: PortalProductCode;
  requestType: string;
  organizationName?: string;
  contactName: string;
  contactEmail: string;
  phone?: string;
  message: string;
  consent: boolean;
  /** Honeypot — forwarded verbatim; the backend silently drops filled traps. */
  website?: string;
};

export type ValidationResult<T> =
  | { ok: true; value: T }
  | { ok: false; errors: Record<string, string> };

function asRecord(body: unknown): Record<string, unknown> {
  return body && typeof body === "object" ? (body as Record<string, unknown>) : {};
}

function optionalTrimmed(value: unknown, max: number): string | undefined {
  if (typeof value !== "string") return undefined;
  const trimmed = value.trim();
  if (!trimmed) return undefined;
  return trimmed.slice(0, max);
}

export function validateCreateTenant(body: unknown): ValidationResult<CreateTenantInput> {
  const record = asRecord(body);
  const errors: Record<string, string> = {};

  const tenantName = typeof record.tenantName === "string" ? record.tenantName.trim() : "";
  if (!tenantName) errors.tenantName = "Workspace name is required.";
  else if (tenantName.length > 255) errors.tenantName = "Workspace name must be at most 255 characters.";

  if (!isPortalProductCode(record.productCode)) {
    errors.productCode = "Unknown product.";
  }

  if (Object.keys(errors).length > 0) return { ok: false, errors };
  return {
    ok: true,
    value: { tenantName, productCode: record.productCode as PortalProductCode },
  };
}

export function validateAccessRequest(body: unknown): ValidationResult<AccessRequestInput> {
  const record = asRecord(body);
  const errors: Record<string, string> = {};

  if (!isPortalProductCode(record.productCode)) {
    errors.productCode = "Unknown product.";
  }

  const requestType = typeof record.requestType === "string" ? record.requestType : "";
  if (!ACCESS_REQUEST_TYPE_SET.has(requestType)) {
    errors.requestType = "Please choose a request type.";
  }

  const contactName = typeof record.contactName === "string" ? record.contactName.trim() : "";
  if (!contactName) errors.contactName = "Your name is required.";
  else if (contactName.length > 120) errors.contactName = "Name must be at most 120 characters.";

  const contactEmail = typeof record.contactEmail === "string" ? record.contactEmail.trim() : "";
  if (!contactEmail) errors.contactEmail = "Email is required.";
  else if (!EMAIL_RE.test(contactEmail)) errors.contactEmail = "Enter a valid email address.";
  else if (contactEmail.length > 320) errors.contactEmail = "Email must be at most 320 characters.";

  const message = typeof record.message === "string" ? record.message.trim() : "";
  if (!message) errors.message = "Please describe your request.";
  else if (message.length > 5000) errors.message = "Message must be at most 5000 characters.";

  if (record.consent !== true) {
    errors.consent = "Please confirm we may contact you about this request.";
  }

  if (Object.keys(errors).length > 0) return { ok: false, errors };
  return {
    ok: true,
    value: {
      productCode: record.productCode as PortalProductCode,
      requestType,
      organizationName: optionalTrimmed(record.organizationName, 255),
      contactName,
      contactEmail,
      phone: optionalTrimmed(record.phone, 40),
      message,
      consent: true,
      website: typeof record.website === "string" ? record.website : undefined,
    },
  };
}

/** True for a plausible non-empty session id string (backend validates ownership). */
export function isSessionIdCandidate(value: unknown): value is string {
  return typeof value === "string" && value.trim().length > 0 && value.length <= 64;
}
