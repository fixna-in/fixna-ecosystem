# Fixna API Security Standard (Phase B Proposal)

> **Status:** PROPOSED — documents **as implemented** today (verified),
> with Phase D/E targets marked. Pending Phase B gate approval.
> Evidence: audit §7, `SecurityConfig.java`, `CookieCsrfFilter`,
> `SessionAuthenticationFilter`, `GlobalExceptionHandler`.

## 1. Authentication mechanisms (both live; document both)

| Scheme | Mechanism | Who uses it | OpenAPI representation (Phase D) |
|---|---|---|---|
| `sessionCookie` | `FIXNA_SESSION` HttpOnly cookie; opaque token, SHA-256 at rest; idle 30m sliding / absolute 24h / max 10 sessions | Central SSO (`/platform/auth/**`, `@fixna/auth-client`, `fixna-web` BFF) | `apiKey` in cookie, name `FIXNA_SESSION` |
| `bearerAuth` | JWT `Authorization: Bearer` (15m access / 7d refresh, `application.yml:90-94`) | Legacy per-module clients (all 5 product webs today) | `http` bearer, `JWT` |
| `razorpaySignature` | `X-Razorpay-Signature` HMAC, verified before parsing | Razorpay → `POST /localboost/billing/webhooks/razorpay` only | `apiKey` in header |

Filter order (`SecurityConfig.java:52-59`): **Bearer wins**; cookie consulted
only when no Bearer auth. `CookieCsrfFilter` Origin-checks cookie mutations
(POST/PUT/PATCH/DELETE); Spring CSRF disabled; stateless; CORS allowlist via
`FIXNA_CORS_ALLOWED_ORIGINS`. Google is an **ID-token POST verified against
JWKS** — do **not** document an OAuth2 authorization-code flow.

**Phase D rule:** global `security` = cookie-or-bearer on protected ops;
public ops (`security: []`): signup/login/google, per-module register/login/
refresh (until retired), portal login, `/consulting/public/**`, `/contact`,
`GET /platform/products{,/*}`, `/api/v1/health/**`. Webhook op: signature
scheme only, never a user session. 27 of 203 ops are `permitAll` today.

## 2. Authorization model (document honestly — do not over-claim)

Four distinct layers; a valid session alone grants **no** product access:

1. **Authenticated Fixna user** (central identity or module token).
2. **Tenant membership** — ACTIVE, fail-closed authenticators
   (`TenantTokenAuthenticator` SPI: localboost, consulting implemented).
3. **Product entitlement** — central `platform.*` entitlements exist, but
   **module APIs do not consult them today** (module access = module
   membership). Enforcing entitlements end-to-end is Phase C/E work tied to
   D-Auth-Bridge; Phase D docs must describe current behaviour.
4. **Product permission** — consulting: real (`Role → RolePermissions →
   ~20 Permission`s via `TenantContext.requirePermission`). LocalBoost:
   membership-role based; `/admin/**` INTERNAL-gated.
   **WebsiteAudit + InvoiceAssistant: `hasPermission()` returns `true`
   unconditionally** (verified `websiteaudit/config/TenantContext.java:54-58`,
   `invoiceassistant/config/TenantContext.java:54-56`) — docs must not claim
   fine-grained authorization there until the Phase E fix lands (with tests).
5. **Platform admin** — central layer has no global admin concept today
   (product-discovery D4); operator actions are DB/service-level.

Tenant isolation: scope derived from authenticated context, never trusted
from client parameters; cross-tenant IDs → 404/403 (verified by spot-read +
`CrossTenantSweepTest` in localboost suite). Client-supplied tenant/member IDs
appear only where re-validated server-side (central invitations/entitlements,
localboost admin — INTERNAL only).

## 3. CSRF

Cookie-authenticated mutations require an `Origin` (or `Referer` fallback)
matching the trusted allowlist (`CookieCsrfFilter`); pre-auth endpoints
(`/auth/login|signup|google`) exempt. Bearer requests are CSRF-immune.
Phase D documents this on every cookie-mutation operation.

## 4. Dangerous operations (auth + audit requirements)

Hard deletes (IA invoice-documents, business/campaign) · payment recording
(consulting `POST /invoices/{id}/payments` — `ManualPaymentProvider`, records
only, **no charge occurs**) · invoice approve/post (confidence gate) ·
proposal send/approve/reject · campaign launch (**mock adapters — no real
spend**) · tenant plan change (INTERNAL) · platform-connection credentials
(mock mode: none stored) · document download URLs (⚠️ targets non-existent
`/api/v1/files/download` — D-IA-Download in Phase E) · extraction approve ·
demo seeding (`POST /localboost/analytics/demo-seed`, write-role gated via
`TenantContext.requireWrite()`, deterministic + idempotent — verified) ·
session revocation (own-only, ownership re-checked — good pattern, keep).

## 5. Webhooks (verified good, one config wart)

`POST /api/v1/localboost/billing/webhooks/razorpay`: `permitAll`,
signature verified before parsing, `existsByEventId` idempotency
(duplicate → 200), processing failure → 500 with error recorded.
`payment.captured/failed` handlers are log-only stubs. Wart: provider binds
`${razorpay.*}` while canonical config is `fixna.razorpay.*` (YAML aliases
both, `application.yml:118-138`) — collapse to one prefix in Phase E.
