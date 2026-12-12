import { describe, expect, it } from "vitest";
import {
  isPortalProductCode,
  isSessionIdCandidate,
  sanitizeProductCodeParam,
  validateAccessRequest,
  validateCreateTenant,
} from "./platform-bff";

describe("sanitizeProductCodeParam", () => {
  it("accepts canonical codes case-insensitively", () => {
    expect(sanitizeProductCodeParam("LOCALBOOST")).toBe("LOCALBOOST");
    expect(sanitizeProductCodeParam("localboost")).toBe("LOCALBOOST");
    expect(sanitizeProductCodeParam("%20consulting%20")).toBe("CONSULTING");
  });

  it("rejects unknown or empty codes", () => {
    expect(sanitizeProductCodeParam("CRM")).toBeNull();
    expect(sanitizeProductCodeParam("")).toBeNull();
    expect(sanitizeProductCodeParam(null)).toBeNull();
    expect(sanitizeProductCodeParam(undefined)).toBeNull();
  });
});

describe("isPortalProductCode", () => {
  it("accepts only the five registry codes", () => {
    expect(isPortalProductCode("HOSPITALITY")).toBe(true);
    expect(isPortalProductCode("hospitality")).toBe(false);
    expect(isPortalProductCode(42)).toBe(false);
  });
});

describe("validateCreateTenant", () => {
  it("accepts a valid payload and trims the name", () => {
    const result = validateCreateTenant({ tenantName: "  Acme Consulting  ", productCode: "CONSULTING" });
    expect(result).toEqual({ ok: true, value: { tenantName: "Acme Consulting", productCode: "CONSULTING" } });
  });

  it("rejects a missing name and unknown product", () => {
    const result = validateCreateTenant({ productCode: "CRM" });
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.errors.tenantName).toBeTypeOf("string");
      expect(result.errors.productCode).toBeTypeOf("string");
    }
  });

  it("rejects overlong names", () => {
    const result = validateCreateTenant({ tenantName: "x".repeat(256), productCode: "LOCALBOOST" });
    expect(result.ok).toBe(false);
  });
});

describe("validateAccessRequest", () => {
  const valid = {
    productCode: "LOCALBOOST",
    requestType: "PRODUCT_ACCESS",
    contactName: "Ada Lovelace",
    contactEmail: "ada@example.com",
    message: "We need LocalBoost for our clinic.",
    consent: true,
  };

  it("accepts a valid payload", () => {
    const result = validateAccessRequest(valid);
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.value.productCode).toBe("LOCALBOOST");
      expect(result.value.consent).toBe(true);
    }
  });

  it("trims optional fields and drops blank ones", () => {
    const result = validateAccessRequest({ ...valid, organizationName: "  Acme  ", phone: "   " });
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.value.organizationName).toBe("Acme");
      expect(result.value.phone).toBeUndefined();
    }
  });

  it("rejects bad email, unknown type and missing consent", () => {
    const result = validateAccessRequest({
      ...valid,
      contactEmail: "not-an-email",
      requestType: "BILLING",
      consent: false,
    });
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.errors.contactEmail).toBeTypeOf("string");
      expect(result.errors.requestType).toBeTypeOf("string");
      expect(result.errors.consent).toBeTypeOf("string");
    }
  });

  it("forwards the honeypot field verbatim", () => {
    const result = validateAccessRequest({ ...valid, website: "http://spam.example" });
    expect(result.ok).toBe(true);
    if (result.ok) expect(result.value.website).toBe("http://spam.example");
  });
});

describe("isSessionIdCandidate", () => {
  it("accepts plausible ids and rejects junk", () => {
    expect(isSessionIdCandidate("abc-123")).toBe(true);
    expect(isSessionIdCandidate("   ")).toBe(false);
    expect(isSessionIdCandidate("")).toBe(false);
    expect(isSessionIdCandidate(123)).toBe(false);
    expect(isSessionIdCandidate("x".repeat(65))).toBe(false);
  });
});
