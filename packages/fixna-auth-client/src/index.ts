/**
 * `@fixna/auth-client` — shared credential-enabled client for the central
 * Fixna identity (`platform-api` `/api/v1/platform/auth/**`).
 *
 * The credential is the HttpOnly `FIXNA_SESSION` cookie scoped to
 * `.fixna.in`: this client never stores tokens, sends
 * `credentials: "include"` on every call, and treats a 401 from `/me` as
 * "signed out" (product shells redirect to the central login with a
 * validated `returnTo`).
 */

export interface AuthUser {
  id: string;
  name: string;
  email: string;
  createdAt: string;
}

export interface TenantSummary {
  tenantId: string;
  tenantCode: string;
  tenantName: string;
  status: string;
}

export interface ProductAccess {
  tenantId: string;
  productCode: string;
  roleCode: string | null;
  entitled: boolean;
}

export interface MeResponse {
  user: AuthUser;
  tenants: TenantSummary[];
  productAccess: ProductAccess[];
}

export interface SessionAuthResponse {
  ok: boolean;
  user: AuthUser;
  returnTo: string;
  message: string;
}

export interface AccessProbe {
  productCode: string;
  tenantId: string | null;
  hasAccess: boolean;
  roleCode: string | null;
  entitled: boolean;
}

export interface FixnaAuthClientOptions {
  /** platform-api origin, e.g. `https://api.fixna.in`. */
  apiOrigin: string;
  /** Product hint sent as `X-Fixna-Product` (e.g. `LOCALBOOST`). */
  product?: string;
  onUnauthorized?: () => void;
}

export class FixnaAuthError extends Error {
  readonly status: number;
  readonly code: string;
  constructor(status: number, code: string, message: string) {
    super(message);
    this.name = "FixnaAuthError";
    this.status = status;
    this.code = code;
  }
}

export class FixnaAuthClient {
  private readonly apiOrigin: string;
  private readonly product?: string;
  private readonly onUnauthorized?: () => void;

  constructor(options: FixnaAuthClientOptions) {
    this.apiOrigin = options.apiOrigin.replace(/\/+$/, "");
    this.product = options.product;
    this.onUnauthorized = options.onUnauthorized;
  }

  private async request<T>(path: string, init: RequestInit = {}): Promise<T> {
    const headers = new Headers(init.headers);
    headers.set("Accept", "application/json");
    if (init.body) headers.set("Content-Type", "application/json");
    if (this.product) headers.set("X-Fixna-Product", this.product);
    const res = await fetch(`${this.apiOrigin}${path}`, {
      ...init,
      headers,
      credentials: "include",
    });
    if (res.status === 401) {
      this.onUnauthorized?.();
      throw new FixnaAuthError(401, "UNAUTHORIZED", "Authentication required");
    }
    if (!res.ok) {
      let code = "AUTH_ERROR";
      let message = `Request failed (${res.status})`;
      try {
        const body = (await res.json()) as { code?: string; message?: string };
        if (body.code) code = body.code;
        if (body.message) message = body.message;
      } catch {
        /* non-JSON error body */
      }
      throw new FixnaAuthError(res.status, code, message);
    }
    if (res.status === 204) return undefined as T;
    return (await res.json()) as T;
  }

  /** Email/password login → sets the FIXNA_SESSION cookie server-side. */
  login(email: string, password: string, returnTo?: string): Promise<SessionAuthResponse> {
    return this.request("/api/v1/platform/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password, returnTo }),
    });
  }

  /** Registration → central identity + session cookie. */
  signup(name: string, email: string, password: string, returnTo?: string): Promise<SessionAuthResponse> {
    return this.request("/api/v1/platform/auth/signup", {
      method: "POST",
      body: JSON.stringify({ name, email, password, returnTo }),
    });
  }

  /** Google sign-in with an ID-token credential (existing OAuth app). */
  loginWithGoogle(credential: string, returnTo?: string): Promise<SessionAuthResponse> {
    return this.request("/api/v1/platform/auth/google", {
      method: "POST",
      body: JSON.stringify({ credential, returnTo }),
    });
  }

  /** Current identity + tenant/product access; null when signed out. */
  async me(): Promise<MeResponse | null> {
    try {
      return await this.request<MeResponse>("/api/v1/platform/auth/me");
    } catch (err) {
      if (err instanceof FixnaAuthError && err.status === 401) return null;
      throw err;
    }
  }

  /** Global logout — server-side revocation before cookie clearing. */
  async logout(): Promise<void> {
    await this.request<void>("/api/v1/platform/auth/logout", { method: "POST" });
  }

  /** Revokes every session of the user (all devices). */
  async logoutAll(): Promise<void> {
    await this.request<void>("/api/v1/platform/auth/logout-all", { method: "POST" });
  }

  /** Product-shell probe: dashboard vs onboarding vs invitation branching. */
  /** Product-shell probe: dashboard vs onboarding vs invitation branching. */
  access(productCode: string, tenantId?: string): Promise<AccessProbe> {
    const qs = tenantId
      ? `?productCode=${encodeURIComponent(productCode)}&tenantId=${encodeURIComponent(tenantId)}`
      : `?productCode=${encodeURIComponent(productCode)}`;
    return this.request<AccessProbe>(`/api/v1/platform/access${qs}`);
  }

  /** Public product directory summaries. */
  listProducts(): Promise<Array<{
    productCode: string;
    productName: string;
    tagline: string | null;
    description: string | null;
    statusNote: string | null;
    productUrl: string | null;
    status: string;
    sortOrder: number;
  }>> {
    return this.request("/api/v1/platform/products");
  }

  /** Explicit product access state for the authenticated user. */
  productAccess(productCode: string, tenantId?: string): Promise<{
    productCode: string;
    authenticated: boolean;
    discoveryAccess: boolean;
    accessState: string;
    operationalAccess: boolean;
    selectedTenantId: string | null;
    eligibleTenants: Array<{
      tenantId: string;
      tenantCode: string;
      tenantName: string;
      roleCode: string | null;
      permissions: string[];
    }>;
    permissions: string[];
    pendingRequestId: string | null;
    requiredAction: string;
  }> {
    const qs = tenantId ? `?tenantId=${encodeURIComponent(tenantId)}` : "";
    return this.request(`/api/v1/platform/products/${encodeURIComponent(productCode)}/access${qs}`);
  }

  /** Submits a Request Assistance enquiry. */
  submitAccessRequest(input: {
    productCode: string;
    tenantId?: string;
    requestType: string;
    organizationName?: string;
    contactName: string;
    contactEmail: string;
    phone?: string;
    message: string;
    consent: boolean;
    website?: string;
  }): Promise<{
    requestId: string;
    productCode: string;
    status: string;
    requestType: string;
    createdAt: string;
    updatedAt: string;
    message: string;
  }> {
    return this.request("/api/v1/platform/product-access-requests", {
      method: "POST",
      body: JSON.stringify(input),
    });
  }



  /** Creates a tenant + OWNER membership + entitlement in one transaction. */
  createTenant(tenantName: string, productCode: string): Promise<{
    tenantId: string; tenantCode: string; tenantName: string; status: string; alreadyExisted: boolean;
  }> {
    return this.request("/api/v1/platform/tenants", {
      method: "POST",
      body: JSON.stringify({ tenantName, productCode }),
    });
  }

  /** Accepts a single-use invitation token as the invited user. */
  acceptInvitation(token: string): Promise<{
    tenantId: string; tenantCode: string; tenantName: string; status: string;
  }> {
    return this.request("/api/v1/platform/invitations/accept", {
      method: "POST",
      body: JSON.stringify({ token }),
    });
  }
}

/**
 * Cross-tab auth-state sync: a global logout in any Fixna tab broadcasts on
 * a BroadcastChannel so other open product tabs drop cached identity
 * immediately (server-side revocation already rejects their next call).
 */
export function watchAuthState(onLogout: () => void): () => void {
  if (typeof BroadcastChannel === "undefined") return () => undefined;
  const channel = new BroadcastChannel("fixna-auth");
  channel.onmessage = (event: MessageEvent) => {
    if (event.data === "logout") onLogout();
  };
  return () => channel.close();
}

export function broadcastLogout(): void {
  if (typeof BroadcastChannel === "undefined") return;
  const channel = new BroadcastChannel("fixna-auth");
  channel.postMessage("logout");
  channel.close();
}
