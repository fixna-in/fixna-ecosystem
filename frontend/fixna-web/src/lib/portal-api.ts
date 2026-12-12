"use client";

import { apiAuthClient } from "./auth-client";
import type { AuthUser } from "./auth-contract";
import type { PortalProductCode } from "./platform-bff";

/**
 * Authenticated portal data client.
 *
 * Talks exclusively to this app's same-origin BFF routes, which proxy to
 * platform-api with the HttpOnly `FIXNA_SESSION` cookie. No token is ever
 * stored in JavaScript storage, and no tenant/product id is trusted from
 * the client — the server derives identity and entitlements from the
 * central session on every call.
 */

export type { PortalProductCode };

export interface TenantSummary {
  tenantId: string;
  tenantCode: string;
  tenantName: string;
  status: string;
}

export interface ProductAccessSummary {
  tenantId: string;
  productCode: string;
  roleCode: string | null;
  entitled: boolean;
}

export interface MeResponse {
  user: AuthUser;
  tenants: TenantSummary[];
  productAccess: ProductAccessSummary[];
}

export interface RegistryProduct {
  productCode: string;
  productName: string;
  tagline: string | null;
  description: string | null;
  statusNote: string | null;
  productUrl: string | null;
  status: string;
  sortOrder: number;
}

export interface EligibleTenant {
  tenantId: string;
  tenantCode: string;
  tenantName: string;
  roleCode: string | null;
  permissions: string[];
}

export interface ProductAccessState {
  productCode: string;
  authenticated: boolean;
  discoveryAccess: boolean;
  accessState: string;
  operationalAccess: boolean;
  selectedTenantId: string | null;
  eligibleTenants: EligibleTenant[];
  permissions: string[];
  pendingRequestId: string | null;
  requiredAction: string;
}

export interface ProductAccessRequestResponse {
  requestId: string;
  productCode: string;
  status: string;
  requestType: string;
  createdAt: string;
  updatedAt: string;
  message: string;
}

export interface SessionView {
  sessionId: string;
  createdAt: string;
  lastActivityAt: string;
  expiresAt: string;
  ipAddress: string | null;
  current: boolean;
}

export class PortalApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors?: Record<string, string>;
  constructor(status: number, code: string, message: string, fieldErrors?: Record<string, string>) {
    super(message);
    this.name = "PortalApiError";
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

async function requestJson<T>(path: string, init: RequestInit = {}): Promise<T> {
  let res: Response;
  try {
    res = await fetch(path, {
      ...init,
      credentials: "include",
      headers: {
        Accept: "application/json",
        ...(init.body ? { "Content-Type": "application/json" } : {}),
        ...init.headers,
      },
    });
  } catch {
    throw new PortalApiError(0, "NETWORK_ERROR", "We could not reach the server. Please check your connection and try again.");
  }
  if (res.status === 204) return undefined as T;
  const data = (await res.json().catch(() => ({}))) as {
    code?: string;
    message?: string;
    errors?: Record<string, string>;
  };
  if (!res.ok) {
    throw new PortalApiError(
      res.status,
      data.code ?? "PORTAL_ERROR",
      data.message ?? data.errors?.form ?? `Request failed (${res.status}).`,
      data.errors,
    );
  }
  return data as T;
}

/** Full identity view: user + tenants + per-product entitlements (`/me`). */
export function fetchMe(): Promise<MeResponse> {
  return requestJson<MeResponse>("/api/auth/me");
}

/** Convenience: signed-in user or null (used by the public header). */
export async function fetchSessionUser(): Promise<AuthUser | null> {
  try {
    const me = await fetchMe();
    return me.user ?? null;
  } catch (err) {
    if (err instanceof PortalApiError && err.status === 401) return null;
    throw err;
  }
}

/** Public product registry (`GET /api/v1/platform/products`). */
export function fetchRegistryProducts(): Promise<RegistryProduct[]> {
  return requestJson<RegistryProduct[]>("/api/platform/products");
}

/** Authoritative per-user access state for one product. */
export function fetchProductAccess(productCode: PortalProductCode): Promise<ProductAccessState> {
  return requestJson<ProductAccessState>(`/api/platform/products/${productCode}/access`);
}

/** Scenario A onboarding: create tenant + OWNER + entitlement atomically. */
export function createTenant(tenantName: string, productCode: PortalProductCode): Promise<{
  tenantId: string;
  tenantCode: string;
  tenantName: string;
  status: string;
  alreadyExisted: boolean;
}> {
  return requestJson("/api/platform/tenants", {
    method: "POST",
    body: JSON.stringify({ tenantName, productCode }),
  });
}

/** Request Assistance enquiry for a product the user cannot yet open. */
export function submitAccessRequest(input: {
  productCode: PortalProductCode;
  requestType: string;
  organizationName?: string;
  contactName: string;
  contactEmail: string;
  phone?: string;
  message: string;
  consent: boolean;
  website?: string;
}): Promise<ProductAccessRequestResponse> {
  return requestJson("/api/platform/product-access-requests", {
    method: "POST",
    body: JSON.stringify(input),
  });
}

/** The user's own active central sessions (Settings > Security). */
export function fetchSessions(): Promise<SessionView[]> {
  return requestJson<SessionView[]>("/api/auth/sessions");
}

/** Revoke one of the user's own sessions (revoking the current one clears the cookie server-side). */
export function revokeSession(sessionId: string): Promise<void> {
  return requestJson<void>("/api/auth/sessions/revoke", {
    method: "POST",
    body: JSON.stringify({ sessionId }),
  });
}

/** Revoke every session of the user on every device. */
export function logoutAll(): Promise<void> {
  return requestJson<void>("/api/auth/logout-all", { method: "POST" });
}

/**
 * Global logout through the existing central mechanism: the BFF revokes the
 * `FIXNA_SESSION` server-side before clearing the cookie, and broadcasts to
 * other tabs (`apiAuthClient.signOut`).
 */
export function signOut(): Promise<void> {
  return apiAuthClient.signOut();
}
