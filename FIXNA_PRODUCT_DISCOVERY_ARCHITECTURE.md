# FIXNA_PRODUCT_DISCOVERY_ARCHITECTURE.md — Architecture & Phased Plan (as implemented)

> **Status:** Implemented (Phases 3–7). Companion documents:
> `FIXNA_PRODUCT_DISCOVERY_AUDIT.md` (Phase 1),
> `FIXNA_PRODUCT_LANDING_PAGE_STANDARD.md`,
> `FIXNA_ACCESS_AWARE_NAVIGATION.md`,
> `FIXNA_PRODUCT_ACCESS_REQUEST_WORKFLOW.md`,
> `FIXNA_PRODUCT_AUTHORIZATION_MATRIX.md`,
> `FIXNA_PRODUCT_ONBOARDING_UX.md`,
> `FIXNA_PRODUCT_FRONTEND_MIGRATION_REPORT.md`,
> `FIXNA_PRODUCT_DISCOVERY_TEST_REPORT.md`.
>
> **Implementation notes (deviations from the Phase 2 proposal):**
> - D1/D3 transitional rule applied as recommended: central access state
>   drives discovery UI + tenant selector; module sessions and module APIs
>   are unchanged. No central↔module tenant bridge was built.
> - Shared package shipped as `packages/fixna-product-ui`
>   (`ProductAccessProvider`, `TenantSelector`, `ProductAccessStatusBadge`,
>   `ProductAccessRequiredBanner`, `RequestAssistanceForm`, `filterNavigation`).
> - Hospitality homepage/request-access provide a local `QueryClientProvider`
>   because that app's root `Providers` has none.
> - Website Audit / Invoice Assistant were **not** migrated in this increment
>   (fast-follow; see migration report).
> - No automated E2E/browser run and no server-side route-guard change in
>   this increment (see test report limitations).

## 1. Principles

1. **Additive only.** No module auth, RBAC, APIs, or routes change behaviour.
   Landing/discovery reads central access state; operational enforcement
   stays server-side in modules (§15.8/15.12/15.14). Hidden nav ≠ security.
2. **One identity, one session** (already built, uncommitted):
   `FIXNA_SESSION` cookie + `/api/v1/platform/auth/**` + Google. No new login.
3. **Fail closed, no flash.** Unknown/loading authz ⇒ discovery UI only;
   operational children/nav never mount before the check resolves.
4. **Registry-driven.** Products, URLs, copy, nav and permissions are data
   (DB registry + per-app TS config), not hard-coded branches — new product
   = metadata + config (§8 future products).
5. **Honest copy.** Only verified capabilities (audit §2.1). Hospitality =
   planned/early. LocalBoost ad execution = mock adapters (disclosed).
6. **Per-app kill switch.** `NEXT_PUBLIC_PRODUCT_DISCOVERY_ENABLED` (default
   `false` in code until each app's phase verifies; enabled via env at
   rollout) lets any app revert to its current shell without redeploying others.

## 2. Decisions required (recommendations in bold)

**D1 — Tenant source of truth for the selector & operational switching.**
Central `platform.tenants` ≠ module tenants (unbridged). **Recommend:**
selector lists central tenants where access-state = ACTIVE for this product;
switching tenant re-probes access, clears that app's react-query cache, and
re-renders nav. It does **not** mint module tokens. Module-internal tenant
switching (login-time selection) is unchanged. A future bridge (linking
central↔module tenant/user rows, then token exchange) is a separate,
explicitly-approved phase — not smuggled into Phases 5–7.

**D2 — Where discovery copy lives.** **Recommend hybrid:** DB
(`platform.products` + V6 columns: `tagline, description, status_note,
product_url, sort_order`) is source for code/name/status/URL/order served by
the API; long-form landing copy + feature cards live in per-app TS config
(design iteration without migrations; matches `fixna-web/content/products.ts`
precedent). Alternative (all copy in DB JSONB) rejected for v1: slower UX
iteration, harder review.

**D3 — Identity composition (transitional rule, until/unless D1 bridge).**
Verified fact: cookie-only requests authenticate as `String` principal with
no `TenantContext`; operational module APIs need module Bearer tokens, so
central-active ≠ operational today. **Recommend rule:**
- Discovery nav/landing: shown to everyone; public copy renders unauthenticated.
- Access-status panel + Request Assistance: shown when central `me()` succeeds.
- Operational nav/pages: shown iff **module session exists** (current
  behaviour preserved — existing users unaffected, Journey C/regression safe).
- Central-ACTIVE but no module session ⇒ landing shows "Continue to
  workspace" → existing module `/login`/`/register` (returnTo preserved).
  Do **not** auto-create module accounts from central ones in this programme.
- No module session + no central session ⇒ central login (`returnTo`), never
  local login for protected entry (Journey B). Local `/login` pages remain
  reachable from landing CTAs for module-direct users.

**D4 — Who administers access requests?** Central roles are per-tenant/
per-product; there is **no global platform-admin** in `identity`. **Recommend:**
v1 = owner-read only (`GET` own request); status transitions via service/DB
by operators, API `PATCH .../status` added only when a platform-admin
definition exists (e.g. env-configured admin user IDs or a `platform_admins`
table — needs owner call). Frontend shows statuses; it never sets them.

**D5 — Canonical domains.** Confirm one URL per product (README `app.fixna.in`
vs `fixna-web` `localboost.fixna.in`; CI `api.fixna.in` vs README
`api.platform.fixna.in`). URLs go in the registry (D2); `returnTo` already
allows any `*.fixna.in`. Programme makes **no** DNS/Vercel/Dokploy changes.

**Scope confirm:** prompt §1 names LocalBoost/Consulting/Hospitality.
**Recommend** framework + registry include all 5 products; rollout order
LocalBoost → Consulting → Hospitality (per §14), WebsiteAudit +
InvoiceAssistant fast-follow with the same components (their `/` is a

## 3. Target architecture

```
fixna.in (fixna-web)                api.*.fixna.in (platform-api)
  /products  ◀── registry copy ──   GET /api/v1/platform/products[/{code}]
  /login     (central, existing)    GET /api/v1/platform/products/{code}/access  (auth: cookie or Bearer)
                                    GET /api/v1/platform/auth/me  (existing)
                                    POST /api/v1/platform/product-access-requests (auth, rate-limited)
                                    GET  .../product-access-requests/{id} (owner only)
product web (each)                  platform schema (V6)
  /            landing (public)       products +discovery columns
  operational routes (unchanged)     product_access_requests (new)
```

Per-app route shape (minimal churn to existing IA):
- **LocalBoost:** `/` already marketing → enrich to landing standard;
  discovery anchors in-page + `/request-access`. Operational routes untouched.
  Entry resolver: `/dashboard` with central-but-no-module session → `/`
  landing + access panel (not `/login`).
- **Consulting:** `/` launcher → landing standard (workspace links shown to
  module-authed users). `/portal`, `/site/[slug]` untouched.
- **Hospitality:** `/` → honest landing (planned badged); `/dashboard`
  placeholder kept, central-authed-no-module → access-required, not `/login`.
- **WA/IA (fast-follow if confirmed):** `/` dashboard → entry resolver:
  none → central login+returnTo; central only → landing; module → dashboard.

## 4. Access-state model (server-computed, single source)

```
accessState ∈ DISCOVERY_ONLY        authenticated, no membership+entitlement+role
            | ONBOARDING_REQUIRED   member, but no entitlement for product
            | ACCESS_REQUESTED      latest request SUBMITTED/UNDER_REVIEW
            | ACTIVE                ACTIVE membership + effective entitlement + role ≥VIEWER
            | ENTITLEMENT_INACTIVE  entitlement exists, not currently effective
            | MEMBERSHIP_INACTIVE   membership exists, not ACTIVE
            | INVITATION_PENDING    pending invitation for user email+product
requiredAction ∈ EXPLORE | REQUEST_ACCESS | CREATE_TENANT | ACCEPT_INVITATION | OPEN_WORKSPACE | NONE
```

Priority (owner-confirm): ACTIVE > ACCESS_REQUESTED > INVITATION_PENDING >
ENTITLEMENT/MEMBERSHIP_INACTIVE > ONBOARDING_REQUIRED > DISCOVERY_ONLY.
Also: `eligibleTenants[]` (only ACTIVE-satisfying), `permissions[]` (central
roles actually granted; never invented), `pendingRequestId?`.
Authenticated-without-access = **200**, not 401/403.

## 5. API contracts (Phase 3; fits existing `/api/v1/platform/**`)

| Endpoint | Auth | Behaviour |
|---|---|---|
| `GET /platform/products` | public | ACTIVE rows, discovery-safe fields (code,name,tagline,statusNote,url,sortOrder) |
| `GET /platform/products/{code}` | public | one product or 404 (existing envelope) |
| `GET /platform/products/{code}/access` | cookie or Bearer | §4 shape; no tenantId → evaluate all user tenants; with tenantId → membership validated first (403 existing semantics) |
| `POST /platform/product-access-requests` | authenticated | §7 validation; user/email from session; tenantId optional & must be own ACTIVE membership; 201+id/status |
| `GET /platform/product-access-requests/{id}` | authenticated | owner-only or 404 (no leak); no PATCH v1 (D4) |

Reuse `/auth/me`, `CentralAccessService`, `SecurityAuditService`,
`FixnaException`. Existing `GET /platform/access` kept working (additive).
New: `identity` controllers `ProductDiscoveryController`,
`ProductAccessController`, `ProductAccessRequestController` (thin) +
services. Add to `SecurityConfig.permitAll`: the two public GETs only.


## 6. Frontend — new shared package `packages/fixna-product-ui`

Source-exported TS (workspace convention; add to each app's
`transpilePackages`): no global-CSS assumptions beyond `@fixna/design-system`
tokens (LB/Consulting plain CSS; Hosp/WA/IA Tailwind — app supplies layout).

- `product-nav.ts`: `ProductNavigationItem{id,label,href,product,group,
  visibility:'PUBLIC'|'DISCOVERY'|'AUTHENTICATED'|'AUTHORIZED',
  requiredPermissions?, minRole?, requiresModuleSession?, order, children?}`
  + `filterNavigation(items, ctx)` (pure, unit-tested).
- `access-context.tsx`: `ProductAccessProvider` — central `me()` + product
  access via react-query (short staleTime, refetch on focus/tenant change);
  `{status:'loading'|'error'|'ready', me, access, selectedTenantId,
  setTenant}`. **No localStorage authz.** Tenant switch → clear product
  queries (Journey E). Fetch failure → discovery-only UI (fail closed).
- Components: `ProductHeader`, `ProductSwitcher`, `TenantSelector`
  (only >1 eligible), `ProductLandingPage`, `ProductHero`,
  `ProductFeatureGrid`, `HowItWorks`, `ProductAccessStatus`,
  `ProductAccessRequired`, `RequestAssistanceForm`, `ProtectedProductRoute`
  (unauth→central login+returnTo; auth-no-access→landing; never mounts
  children pre-check), `PermissionGuard`.
- Per-app: `src/product/landing-content.ts` (verified copy, honest
  `availability:'available'|'planned'`) + `src/product/navigation.ts`.
  Existing `app-shell.tsx` refactored to consume package (visual parity goal).

### 6.1 Draft nav mapping (finalised per app in Phases 5–7)

- **LocalBoost** discovery: Overview `/`, Features `/#features`,
  How It Works `/#how-it-works`, Request Access `/request-access`.
  Operational unchanged: Dashboard, Businesses, Campaigns, Leads.
  (No Analytics/Team/Billing pages exist — never promised.)
- **Consulting** discovery: same pattern. Operational unchanged: Clients,
  Projects, Meetings, Proposals, Invoices, Website, Website audits, AI.
- **Hospitality:** discovery + Request Access only. `/dashboard` stays
  placeholder, honestly labelled. No fabricated modules.
- Visibility: PUBLIC anyone · DISCOVERY anyone (copy pre-auth allowed) ·
  AUTHENTICATED central session · AUTHORIZED module session (D3; per-route
  Permission tightening = Phase 8 hardening, only where modules enforce it).

## 7. Request Assistance (Phase 3 backend + Phase 4 form)

Table `platform.product_access_requests` (V6):
`id, user_id FK users, product_id FK products, tenant_id NULL FK tenants,
request_type, organization_name, contact_name, contact_email, phone NULL,
message, consent BOOLEAN, status CHECK(SUBMITTED|UNDER_REVIEW|NEEDS_INFORMATION|
APPROVED|REJECTED|CLOSED), assigned_to NULL, created_at, updated_at`.
V6 also: products discovery columns (D2); platform_user grants (V4/V5 pattern).
RequestTypes: PRODUCT_ONBOARDING, PRODUCT_ACCESS, PRODUCT_INFORMATION,
PRICING_ENQUIRY, TECHNICAL_ASSISTANCE, OTHER.
Rules: user/email from session (prefill editable, server trusts session);
product validated vs registry; tenantId optional, must be own ACTIVE
membership else 403; honeypot + shared limiter (new in fixna-platform-common,
e.g. 5/hr/user + 20/day/IP — tune); duplicate SUBMITTED/UNDER_REVIEW for
(user,product) → 409 with existing id; audit `PRODUCT_ACCESS_REQUESTED`
(no message body); never log PII/tokens. Form: RHF+zod (deps already in
LB/Cons/Hosp/WA/IA), double-submit disabled, content preserved on error.
Confirmation per prompt §7 (no SLA promise).


## 8. Security & tenant isolation (Phase 8 verifies each)

Server: module APIs unchanged (already fail-closed); new endpoints derive
identity from session/Bearer only (client ids = hints, re-validated);
owner-only request read; public discovery = registry fields only.
Frontend: `ProtectedProductRoute` mounts nothing pre-check; tenant switch
clears cache; `returnTo` via existing sanitizers (server re-validates);
no new token storage (central = HttpOnly cookie; module as-is).
Cookies/CORS/CSRF untouched. Direct-URL matrix §11. Global logout: existing
central revoke + BroadcastChannel; landing shells also clear module tokens
(LB/Consulting already; add where touched).

## 9. Phased plan (gate per phase: tests+builds green; never auto-deploy)

| Phase | Deliverable | Exit gate |
|---|---|---|
| 0 gate | Commit central-SSO workstream; baseline run | platform-api tests + 6 builds pass |
| 3 | V6; discovery+access+request APIs; shared limiter; backend tests | `test:platform-api` green; migration validated |
| 4 | `fixna-product-ui` + unit tests; auth-client gains products/access/request fns | pkg tests + typecheck green |
| 5 | LocalBoost landing/shell/resolver/selector/form (flag default off) | build+test; journeys A–F script |
| 6 | Consulting same (+vitest harness); portal/public untouched | build(+test); regression checklist |
| 7 | Hospitality honest landing; fix fixna-web LIVE claim | build; copy review |
| 7.5* | WA/IA fast-follow (*only if scope confirmed) | builds green |
| 8 | Security/regression matrix §11; fix findings | test report draft |
| 9 | §13 docs finalised; rollback notes; release checklist | owner deploy approval (separate) |

Rollback: frontend revert/flag-off per app; backend additive (V6 harmless
unused; revert code, keep DB). No destructive migrations (§15.11).

## 10. Testing plan (harnesses that exist; §12)

Backend (JUnit/MockMvc): every §4 state; public discovery unauth;
auth-no-access=200; cross-tenant 403; request validation/consent/dup/
rate-limit; owner vs non-owner GET; audit; full regression (identity +
module suites).
Frontend: `filterNavigation` matrix; context loading/error/ready; form
validation + preserve-on-error; per-app smoke (landing unauth; no nav flash;
direct-URL). E2E: Playwright dep exists, **no harness** — v1 browser
validation = scripted manual checklist (§11); automated E2E = follow-up
(declared limitation). Consulting vitest added Phase 6. CI extended only
Phase 9 with owner approval.


## 11. Direct-URL / journey matrix (Phase 8 extract)

Per app × {unauth, central-only, module-session, revoked}: `/` landing
renders; operational URL (LB /dashboard,/campaigns/new; Cons /clients,
/invoices; Hosp /dashboard) ⇒ login+returnTo / landing / workspace / blocked.
Tenant switch: no leak, nav re-probes. Logout tab A ⇒ tab B discovery-only.
Tampered tenantId ⇒ 403/no data. `returnTo=https://evil…` ⇒ `/`.

## 12. Docs (§13) — finalised Phase 9

This file (existing-vs-proposed §3, contracts §5) ·
`FIXNA_PRODUCT_LANDING_PAGE_STANDARD.md` ·
`FIXNA_ACCESS_AWARE_NAVIGATION.md` ·
`FIXNA_PRODUCT_ACCESS_REQUEST_WORKFLOW.md` (§7) ·
`FIXNA_PRODUCT_AUTHORIZATION_MATRIX.md` (§6.1 final) ·
`FIXNA_PRODUCT_ONBOARDING_UX.md` (journeys A–F) ·
`FIXNA_PRODUCT_FRONTEND_MIGRATION_REPORT.md` ·
`FIXNA_PRODUCT_DISCOVERY_TEST_REPORT.md`.

## 13. Risks & open items

- Central↔module non-bridge (D1/D3): "active centrally, sign in again" UX —
  mitigated by "Continue to workspace" copy; bridge = future approved phase.
- SSO workstream churn conflicts Phases 3–4 — mitigated by Gate 0.
- Plain-CSS vs Tailwind split in shared package — Phase 4 spike; fallback:
  headless components + per-app classes.
- Domain drift (D5) — registry wins once owner confirms.
- No automated E2E v1 (§10 limitation).

## 14. What approval means

Approve (+D1–D5, scope) → Phase 0 gate, then 3→4→5…; stop at each exit
gate. No Phase 5 writes until 0/3/4 pass. No deploy/DNS without separate
approval. Acceptance criteria (§16 of prompt) verified Phase 8/9.

dashboard today, needs the entry-resolver). Owner to confirm inclusion.
