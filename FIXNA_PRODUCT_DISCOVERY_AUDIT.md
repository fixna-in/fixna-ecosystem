# FIXNA_PRODUCT_DISCOVERY_AUDIT.md — Phase 1 Repository Audit

> **Status:** Phase 1 complete. **No implementation code was changed for this
> task.** Proposed architecture/plan: `FIXNA_PRODUCT_DISCOVERY_ARCHITECTURE.md`.
> All findings from working tree on branch `dev` (2026-12-10).

---

## 0. Headline findings

1. **Central SSO + tenancy + entitlement layer already exists — uncommitted.**
   HEAD (`3e0953f`, `dev`) does not contain it. `git status`: ~45 modified +
   ~40 untracked files: backend `identity/session/*`, `Central*` models,
   `CentralAuthController`, `CentralTenantController`, `CentralAccessService`,
   Flyway `platform/V5__central_identity_sessions_tenancy.sql`, package
   `packages/fixna-auth-client`, per-app `src/lib/sso.ts` in all 5 product webs.
   **Review/test/commit that workstream first; build on it, don't duplicate
   it (§15.4/15.5).**
2. **Two parallel authorization worlds, not yet linked:**
   - *Central* (uncommitted): `platform.users`, `FIXNA_SESSION` HttpOnly
     cookie, `platform.tenants/tenant_memberships/tenant_product_entitlements/
     tenant_membership_roles/products` (V5), roles OWNER/ADMIN/MANAGER/MEMBER/
     VIEWER, `CentralAccessService` 3-layer check.
   - *Per-module* (committed, prod): each module owns `users/tenants/
     tenant_memberships` in its schema, own register/login/refresh Bearer JWT
     (`tenantId`+`role`), own RBAC vocabulary.
   V5 intends a bridge ("module UUIDs linked to central tenants during
   onboarding") — **no linking code exists** (§3.3).
3. **No product-discovery API, no product-access-request feature.**
   `ProductAccessRequest`, `/platform/products`, `/me/products` — zero hits.
   `platform.products` = code/name/status only.
4. **No access-aware navigation.** Hard-coded sidebar arrays rendered
   unconditionally (LocalBoost `app-shell.tsx:13-18`, Consulting `:12-21`).
   No tenant selector, product switcher, or guard component anywhere.
5. **No frontend middleware in any app.** Protection = client `useEffect` +
   `router.replace('/login')` / localStorage checks. Authenticated-but-
   unauthorized indistinguishable from unauthenticated.
6. **Domains conflict:** README: LocalBoost=`app.fixna.in`, Consulting=
   `consulting.fixna.in`, WebsiteAudit=`websiteaudit.fixna.in`, Invoice=
   `invoice.fixna.in`, Hospitality=`hospitality.fixna.in`, API=
   `api.platform.fixna.in`, corporate=`fixna.in`. `fixna-web/products.ts`
   links LocalBoost→`localboost.fixna.in`. CI uses `api.fixna.in`.
   **Registry-drive URLs; no DNS changes (§15.10).**

## 1. Backend — `backend/platform-api` (Spring Boot 3.5.6 / Java 21)

One deployable, one `platform_db`, schema+Flyway per module. Shared lib
`backend/libs/fixna-platform-common` (ApiError envelope, RequestId, headers,
`MembershipRole`, billing). Modules: `common` 3 files, `identity` 41,
`contact` 4, `localboost` 167, `consulting` 194, `hospitality` 30,
`websiteaudit` 53, `invoiceassistant` 67 Java files.

| Module | Prefix | Schema/Flyway | Verified capability |
|---|---|---|---|
| common | `/api/v1/health/**` | — | Single `SecurityConfig`, health |
| identity | `/api/v1/platform/auth/**`, `/platform/tenants\|invitations\|entitlements\|access` | platform V1–V5 | Central SSO (uncommitted) + legacy auth |
| contact | `/api/v1/contact` | platform V2 | Public enquiry→`contacts`. No product/user/status/rate-limit |
| localboost | `/api/v1/localboost/**` | localboost V1–V12 | businesses, campaigns(+geo/audiences/creatives), leads, analytics, AI advisory, mock platform adapters, Razorpay billing, admin |
| consulting | `/api/v1/consulting/**` | consulting V1–V9,V15,V17–V20 | clients, projects/tasks, meetings, proposals, invoices(recording), portal, public site, services, testimonials, mock AI |
| hospitality | `/api/v1/hospitality/**` | hospitality V1–V5 | **Auth + `/me` only.** No domain endpoints |
| websiteaudit | `/api/v1/website-audit/**` | websiteaudit V1–V6 | audits, async crawl jobs, CSP report, advisory AI |
| invoiceassistant | `/api/v1/invoice-assistant/**` | invoiceassistant V1–V11 | PDF intake/extraction, confidence workflow, export |

### 1.1 Security (`common/config/SecurityConfig.java`, verified)

One chain (test-guarded): stateless; Spring CSRF off (`CookieCsrfFilter`
Origin guard for cookie mutations); CORS withDefaults; order
`RequestId→Headers→Jwt→Session→CookieCsrf`. **Bearer wins; cookie only if
no Bearer auth** (`SessionAuthenticationFilter:47`).
`permitAll`: platform signup/login/google, per-module register/login/refresh,
consulting portal login + `/public/**`, `/contact`, Razorpay webhook
(signature-verified), health/actuator/swagger. Else `/api/v1/**` authenticated.
`JwtAuthenticationFilter` delegates `tenantId`/`role` tokens to
`TenantTokenAuthenticator` SPI (fail-closed membership re-check). Only
LocalBoost + Consulting implement it.

### 1.2 Central identity layer (uncommitted — the foundation)

Backend: `SessionService` (server-side, SHA-256 only), `FixnaSessionCookieService`,
`GoogleTokenVerifier` (existing OAuth app), `ReturnToValidator` (single-slash
relative, `*.fixna.in` HTTPS, CORS allowlist, localhost-http dev; else `/`).
`CentralAuthController`: POST login/signup/google (mint cookie+audit),
GET `/me`→`{user,tenants[],productAccess[{tenantId,productCode,roleCode,entitled}]}`,
POST logout (revoke **first**, then clear cookie), logout-all, sessions list/revoke.
`CentralTenantController`: POST `/tenants` (any authenticated user → tenant +
OWNER + entitlement atomically), POST `/invitations` + `/accept` (ADMIN+ to
create; invited-email match to accept), POST `/entitlements` (ADMIN+),
GET `/access`→`AccessProbe{productCode,tenantId,hasAccess,roleCode,entitled}` —
**no-tenantId branch is weak**: `hasAccess = any membership exists`,
role/entitled null/false. Replace in Phase 3 (§6 shape).
`CentralAccessService`: ACTIVE membership → effective entitlement → role ≥ min,
fail-closed, indistinguishable denials. Tests present (uncommitted):
`CentralAccessServiceTest`, `CentralLogoutSecurityTest`, `ReturnToValidatorTest`,
`SessionServiceTest`.

Frontend `packages/fixna-auth-client`: `FixnaAuthClient` (credentials:include,
no token storage): login/signup/google, `me()` (401→null), logout(All),
`access()`, `createTenant()`, `acceptInvitation()`, `watchAuthState`/
`broadcastLogout` (BroadcastChannel), `sanitizeReturnTo`/`centralLoginUrl`.
Per-app `sso.ts` (identical ×5): `platformApiOrigin()`, `centralLoginUrl()`
(default `https://fixna.in`), `globalLogout()`. `fixna-web` BFF
`/api/auth/{login,signup,google,logout,me}`.
**Gap: `centralLoginUrl/access/createTenant/acceptInvitation` have zero call
sites in product pages.** Plumbing exists; shells don't consume it.

### 1.3 Per-module auth/RBAC (committed — preserve, §15.8)

| Module | Auth | Web token storage | RBAC |
|---|---|---|---|
| LocalBoost | `/auth/{register,login,refresh,logout}` | access in-memory; refresh `localStorage[fixna.refreshToken]` | `MembershipRole` OWNER/ADMIN/MKTG_MGR/MKTG_USER/VIEWER/AGENCY_*; register=tenant+OWNER; `LocalBoostTenantTokenAuthenticator` fail-closed |
| Consulting | `/auth/*` + `/portal/auth/login` | staff in-memory+`fixna.consulting.refreshToken`; portal separate | `Role`→`RolePermissions`→20 `Permission`s enforced. Portal `clientId` claim — don't break |
| Hospitality | `/auth/{register,login,refresh}`+`/me` | localStorage tokens (fetch context; axios unused) | membership exists; JWT `tid` claim, no `jti` |
| WebsiteAudit | `/auth/*` | localStorage tokens | `Permission` exists, `hasPermission()` stubs `true`; no `jti` |
| InvoiceAssistant | `/auth/*` | localStorage tokens | same stub quirk |

**Implication:** today operational authz = module JWT claims; central
`/me`+`/access` is identity-level (uncommitted). They can disagree until
bridged. Phase 2 D3 defines composition; operational credential stays module
Bearer (additive design — no duplicate auth, §15.4).

### 1.4 Rate limiting & Flyway

Per-module `RateLimiter/RateLimitFilter` copies (not in common lib);
`/api/v1/contact` unlimited server-side (fixna-web BFF has honeypot+limiter;
direct platform-api calls bypass it). New endpoints need limiter — propose
shared one in `fixna-platform-common` (Phase 3), not a 6th copy.
Flyway per-schema, never merged: platform V1–V5, localboost V1–V12,
consulting V1–V9+V15,V17–V20, hospitality V1–V5, websiteaudit V1–V6,
invoiceassistant V1–V11. New tables → **platform V6 only** (V4/V5 grant pattern).

## 2. Frontend — 6 Next.js apps (App Router, React 19, Next 16)

All: `src/app`, **no middleware**, no SSR auth, workspace `@fixna/*` packages.

| App | `/` today | Operational routes | Auth/nav today |
|---|---|---|---|
| localboost-web | Marketing landing (hero, 3 cards, mock-adapter note) | dashboard, businesses/[id], campaigns/new/[id], leads | Module Bearer; `app-shell` hard-coded 4-item sidebar; logout→`/login` |
| consulting-web | Workspace launcher (public) | clients, projects, meetings, proposals, invoices, website, website-audits/[id], ai, portal, site/[slug] | Module Bearer (+portal); hard-coded 8-item sidebar unconditional |
| hospitality-web | Marketing hero (aspirational, G10) | login, register, dashboard (placeholder) | fetch AuthProvider; dashboard→`/login`; inline headers, no shell |
| website-audit-web | **Dashboard** (→`/login` if no token) | login, audits/[id] | localStorage tokens; inline header |
| invoice-assistant-web | **Dashboard** (→`/login` if no token) | login, documents/[id] | localStorage tokens; inline header |
| fixna-web | Corporate (login host) | about, products, what-we-do, consulting, technology, industries, contact, login, signup, privacy-policy, terms | Central cookie via BFF; products = static `content/products.ts` |

Journey B today: central-authenticated user without module session hits local
`/login` (WA/IA); module user without permission sees full sidebar, fails only
on API 401/403. No landing-instead-of-login branch anywhere.

### 2.1 Verified capabilities for landing copy (no invention, §4)

- **LocalBoost real:** businesses, campaigns+geo/audience/creative, leads,
  analytics, advisory AI (human-approved), billing/admin APIs. **Mock:**
  Google/Meta/WhatsApp execution simulated, no live spend (disclosed).
  No Team/Billing web pages — never promise in nav.
- **Consulting real:** clients, engagements/projects/tasks, meetings,
  proposals, invoices (recording, no gateway), portal, public site, services,
  testimonials, advisory AI templates.
- **Hospitality NOT real:** auth+`/me` only; dashboard "Coming soon".
  `fixna-web` LIVE claim unsupported — fix Phase 7 (G10).
- **WA/IA:** real/LIVE; out of prompt scope, framework must include (registry).


## 3. Gap analysis vs. prompt requirements

| # | Requirement | Current | Work (phase) |
|---|---|---|---|
| G1 | Discover all products | Static `fixna-web/products`; roots are marketing or login-redirect dashboards | Discovery API (3) + landings (5–7); directory registry-fed |
| G2 | Landing for authenticated-no-access; no login redirect | Nowhere; WA/IA `/`→local `/login` | Shell: central `me()` → landing; unauth→central login+returnTo (5–7) |
| G3 | Access-aware nav from platform-api | Hard-coded, unconditional | Nav config+filter in shared pkg (4); per-app config (5–7) |
| G4 | Tenant selector | Absent; module JWTs single-tenant | D1 decision; selector from `/me` tenants w/ product access; cache-clear on switch (4–5) |
| G5 | Explicit access-state model | `/access` boolean-ish; no-tenant branch misleading | `GET /platform/products/{code}/access` per §6 shape (3) |
| G6 | Discovery API | Absent; registry = code/name/status | V6 columns **or** frontend-held copy (D2) (3) |
| G7 | Request Assistance | Absent; `/contact` lacks product/user/status/limit | `product_access_requests` + auth POST/GET, platform V6 (3) |
| G8 | Shells consume central session | Plumbing unused; Bearer-first | Shells call `me()`+probe pre-nav-render; no flash (5–7) |
| G9 | Fail closed if API down | 401→clear token only | Unknown-authz ⇒ discovery-only, no operational fetch (4) |
| G10 | Honest Hospitality copy | Landing+directory claim LIVE features | Planned/early-access copy (7) |
| G11 | Verified footer links | Only fixna-web has `/privacy-policy`,`/terms` | Reuse `https://fixna.in/…`; invent nothing (4) |
| G12 | Tests | Backend identity tests (uncommitted); consulting-web **no harness** | Shared-pkg unit tests; add consulting harness (6) |

### 3.1 Conflicts/risks for Phase 2

1. **Identity duplication:** central `platform.users` vs module `users`.
   Landing authz (central) and operational authz (module JWT) can disagree.
2. **Tenant duplication:** central `platform.tenants` vs module tenants (D1).
3. **`/access` no-tenant semantics** must not drive nav as-is.
4. **Domain inconsistency** (`app.` vs `localboost.`; CI `api.fixna.in` vs
   README `api.platform.fixna.in`) — registry- URLs; returnTo already
   host-agnostic (`*.fixna.in`). No DNS changes.
5. **Working-tree risk:** ~85 uncommitted files incl. security-critical auth.
   **Gate: test+commit that workstream before Phase 5 stacking.**

## 4. Existing vs. required (summary)

```
TODAY:  product web --Bearer--> module API; hard-coded nav; local /login
        central cookie layer (uncommitted): /me, /access, tenants, invites
TARGET: product web --cookie me()/access--> platform-api (discovery+state)
          ├ landing route (authenticated-reachable)
          ├ access-aware nav (shared pkg + per-app config)
          └ operational routes (module Bearer unchanged, server-enforced)
        platform-api + discovery API + access-state API + access-requests (V6)
```

Target is additive: module auth/RBAC/APIs untouched (§15.8/15.9).

## 5. Verification performed / not performed

Read: AGENTS.md, architecture/compat reports, skill refs, SecurityConfig, all
central identity controllers/services/session classes, contact module, V5,
fixna-auth-client, every `package.json`, layouts/shells/auth-contexts/root
pages, fixna-web content, implementation-status, CI. Searched controllers,
RBAC, TenantTokenAuthenticator, auth-client usage, token storage, rate
limiting, access-request (absent), legal routes, domains. Full dir
inventories + git status/log.
**Not run:** builds/tests (audit-only; baseline run = Phase-2 entry gate).
No code changed.

## 6. Blockers for Phase 2 sign-off

1. Uncommitted central-SSO workstream: review → test
   (`npm run test:platform-api`, per-app builds) → commit. **Owner decision.**
2. Decisions D1 tenant source-of-truth, D2 discovery-copy home,
   D3 identity composition (architecture doc).
3. Canonical product domains confirm (owner; no changes by this programme).


