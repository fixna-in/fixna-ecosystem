# Fixna Platform API — OpenAPI / Swagger Audit (Phase A)

> **Status:** Phase A complete. **No application code was changed for this
> audit.** Gate: review §9 before Phase B/C destructive work.
> **Branch/HEAD:** `dev` @ `983abb1` (2026-12-10). Working tree clean at audit start.
> **Sources:** repository implementation (source of truth) vs. attached
> `api-docs.json` (`C:\Users\Dell\Downloads\api-docs.json`, 111,210 bytes,
> last written 2026-12-10 18:04 IST).

---

## 1. Executive summary

1. **The attached spec is stale, not wrong-shaped.** It was generated at 18:04,
   before the two central-identity commits landed (`3097f2f` 18:56,
   `983abb1` 19:47). Result: **18 implemented operations are absent by path**,
   and a 19th (`POST /platform/auth/signup`) is present only with the wrong
   legacy contract (§4.1) — all of them the new central Platform surface
   (`/api/v1/platform/**`, 20 ops in code vs 2 in spec).
   **No operation exists in the spec that is absent from code** (the 2 apparent
   mismatches were parser artifacts — see §4.2).
2. **Central authentication already exists and is committed** — cookie-session
   SSO (`FIXNA_SESSION`), Google, global logout/session revocation, tenant
   onboarding, invitations, entitlements, product discovery/access. But it was
   built *additively*: **all five legacy per-product Bearer auth stacks are
   still live, exported `permitAll`, and actively consumed by every product
   web.** Today there are effectively **two identity systems and two tenancy
   systems**. Consolidation (Phase C) is a migration + bridge problem, not a
   greenfield build.
3. **OpenAPI generation is annotation-driven (springdoc 2.8.13)** from a single
   `OpenApiConfig` bean that still carries the legacy LocalBoost title and
   declares **no `securitySchemes`, no tags metadata, no servers**. Tags and
   summaries come from `@Tag`/`@Operation` on controllers; **no controller sets
   an explicit `operationId`** — springdoc derives them from handler names,
   hence 90/185 generic IDs (`get`, `update_12`, `login_6`, …) in the attached
   spec. Several central/platform controllers have **no `@Tag`/`@Operation` at
   all**, falling back to class-name-derived tags (`auth-controller`,
   `health-controller`, …) — which is exactly why they render as an
   undocumented blob.
4. **Both real credential mechanisms exist and both must be documented:**
   Bearer JWT (legacy product clients; *wins* when present) and the HttpOnly
   `FIXNA_SESSION` cookie (central SSO; Origin-checked by `CookieCsrfFilter`).
   Documenting only one would misrepresent the running system.
5. **Error contract already exists** — `ApiError{timestamp,status,code,message,
   path,requestId}` from `fixna-platform-common` (`GlobalExceptionHandler`),
   no stack traces, query strings stripped. It is simply not referenced from
   any operation (spec documents `200` only, for all 185 operations).
6. **Known security-relevant quirks** (already in
   `.agents/skills/fixna-ecosystem-map/references/known-quirks.md`, re-verified):
   `hasPermission()` stubs returning `true` in websiteaudit + invoiceassistant;
   missing `jti` in websiteaudit/hospitality JWTs; invoice-assistant
   `download-url` pointing at a non-existent `/api/v1/files/download`;
   pagination ignored in `InvoiceDocumentService.list()`; upload rate-limit
   path mismatch; Razorpay property-prefix duplication (now aliased in YAML).
7. **Encoding is broken in source**, not just in the JSON: em-dashes in
   `@Operation` summaries/Javadoc were double-encoded before commit, and

---

## 2. Method

- **Code inventory:** extracted every `@GetMapping/@PostMapping/@PutMapping/
  @PatchMapping/@DeleteMapping` under
  `backend/platform-api/src/main/java` (51 `@RestController` classes),
  resolving each class-level `@RequestMapping` prefix, `@Tag`, `@Operation`
  summary, and handler name. Cross-checked against `SecurityConfig`
  `permitAll` list and the spec's path set.
- **Spec parse:** parsed `api-docs.json` programmatically (paths, operations,
  tags, operationIds, responses, security, servers, schemas).
- **Auth deep-dive:** read `CentralAuthController`, identity `AuthController`,
  `CentralTenantController`, `ProductDiscoveryController`,
  `ProductAccessRequestController`, `SecurityConfig`, consulting
  `AuthService`/`PortalAuthController`, localboost + hospitality auth
  controllers, invoice-assistant document/me/job controllers, Razorpay
  webhook controller, `OpenApiConfig`, `ApiError`/`GlobalExceptionHandler`,
  all `application*.yml`, and `pom.xml`.
- **Frontend consumers:** searched `frontend/**` + `packages/**` for
  `auth/(register|login|signup|refresh|logout|google|me|session)`,
  `platform/auth`, `NEXT_PUBLIC_API_BASE_URL`, `API_BASE`/`baseURL`.
- **History:** `git log` to date the spec vs. central-identity commits.

**Parser caveat (transparency):** the automated extractor does not handle
`@GetMapping(path = "…")`, `consumes = …`, bare `@PostMapping` on a
class-mapped root, or multi-line handler signatures perfectly. Two concrete
false negatives were found and manually verified (§4.2). Others of the same
shape may exist; §4.3 lists the verification step required before Phase B
freezes the catalog. Handler names in the machine extraction are therefore
indicative, not authoritative — the committed catalog (deliverable 4) must be
regenerated with a correct parser or from a running instance.

**Not run:** builds/tests (Phase A is audit-only). Baseline test run is a
Phase B entry gate (§9).

---

## 3. How OpenAPI is generated today

| Aspect | Finding |
|---|---|
| Library | springdoc-openapi **2.8.13** (`springdoc-openapi-starter-webmvc-ui`), `backend/platform-api/pom.xml:39` |
| Config bean | `localboost/common/config/OpenApiConfig.java` — title `Fixna LocalBoost API`, version `v1`, LocalBoost-only description. No servers, no security schemes, no external docs. **This single bean is the only `OpenAPI` customization in the backend.** |
| Paths | `/v3/api-docs`, UI `/swagger-ui.html` (`application.yml:76-80`) |
| Prod | springdoc **disabled** entirely (`application-prod.yml:59-63`) — attached JSON therefore came from a non-prod profile/render. Correct posture; keep. |
| Tags | From `@Tag(name, description)` on 37 controller classes. Duplicates arise naturally: two LocalBoost controllers both declare `campaigns` (different descriptions), two declare `ai` (consulting + localboost). |
| OperationIds | **None set explicitly anywhere.** springdoc falls back to handler method names; collisions get `_1`, `_2` suffixes. 90 of 185 spec operationIds are generic (`get`, `create_5`, `list_14`, `login_6`, `update_12`, …). |
| Summaries | `@Operation(summary=…)` on most module controllers; **absent** on all central identity/platform controllers, `ContactController`, shared `HealthController` → 5 operations with no summary in spec, plus auto-generated class-name tags (`auth-controller`, `me-controller`, `health-controller`, `readiness-controller`, `contact-controller`, `Authentication`). |
| Responses | springdoc default: `200` with inferred schema only. Controllers actually return `201` (creates), `202` (async/honeypot), `204` (logout/delete) — **none documented**. Error envelope never referenced. |
| Security | **No `securitySchemes`, no security requirements anywhere** in code or spec. |
| Schemas | 121 component schemas; inferred from DTOs/records. Mostly healthy. |

Conclusion: the fix is annotation/config-level in Phase D — correct
`OpenApiConfig` (title, description, servers, security schemes, tag metadata),
product-prefix every `@Tag`, set explicit `operationId`s, add reusable
`@ApiResponse` content. No JSON hand-editing.

   invoice-assistant files show triple-encoding. Fixing the JSON alone cannot
   fix this; the Java sources need a UTF-8 cleanup pass (Phase D). Confirmed by
   search: `Ã¢â‚¬â€` (double-encoded em-dash `â€”`) appears across consulting AI
   (`AiSuggestionResponse.ADVISORY_DISCLAIMER` — a user-visible string),
   localboost audit/config classes, and invoice-assistant sources remain
   triple-encoded at HEAD. 5 spec summaries carry mojibake.

**Counts.** Code: **203 operations / 50 controllers** (re-extraction, this
continuation; method mix POST 92 / GET 80 / PUT 18 / DELETE 12 / PATCH 1 —
the single `PATCH` is `PATCH /localboost/leads/{id}/status`). Attached spec:
**185 operations / 140 paths**. Delta: 18 central platform ops present in code
only (by path; +1 platform op present-by-path with wrong contract, §5.3);
0 ops in spec only (the 2 first-pass "spec-only" rows were parser artifacts,
§4.2). 203 − 185 = 18 reconciles exactly. There are no phantom documented endpoints and no
undocumented module endpoints (subject to the §4.3 re-extraction caveat).

---

## 4. Code ↔ spec diff

### 4.1 In code, missing from attached spec (18 absent by path + 1 wrong contract, all Platform)

These arrived in `3097f2f` + `983abb1`, after the spec snapshot:

| # | Method + path | Controller | Notes |
|---|---|---|---|
| 1 | `POST /api/v1/platform/auth/login` | `CentralAuthController` | Cookie-session login (canonical new) |
| 2 | `POST /api/v1/platform/auth/signup` | `CentralAuthController` | Cookie-session signup (canonical new) — **spec contains the legacy Bearer twin at this same path with a different contract; see §5.3** |
| 3 | `POST /api/v1/platform/auth/google` | `CentralAuthController` | Google ID-token → session |
| 4 | `GET /api/v1/platform/auth/me` | `CentralAuthController` | `{user, tenants[], productAccess[]}` |
| 5 | `POST /api/v1/platform/auth/logout` | `CentralAuthController` | Revoke-first global logout → 204 |
| 6 | `POST /api/v1/platform/auth/logout-all` | `CentralAuthController` | Revoke all user sessions → 204 |
| 7 | `GET /api/v1/platform/auth/sessions` | `CentralAuthController` | List own sessions |
| 8 | `POST /api/v1/platform/auth/sessions/revoke` | `CentralAuthController` | Revoke one own session → 204 |
| 9 | `POST /api/v1/platform/auth/legacy/signup` | identity `AuthController` | Legacy Bearer signup (201/400, `AuthResponse`) |
| 10 | `POST /api/v1/platform/tenants` | `CentralTenantController` | Create tenant + OWNER + entitlement (201) |
| 11 | `POST /api/v1/platform/invitations` | `CentralTenantController` | Admin+ invitation (201) |
| 12 | `POST /api/v1/platform/invitations/accept` | `CentralTenantController` | Accept by email match (200) |
| 13 | `POST /api/v1/platform/entitlements` | `CentralTenantController` | Grant/update entitlement (ADMIN+) |
| 14 | `GET /api/v1/platform/access` | `CentralTenantController` | Access probe (has weak no-tenantId branch — §7.2) |
| 15 | `GET /api/v1/platform/products` | `ProductDiscoveryController` | Public registry list |
| 16 | `GET /api/v1/platform/products/{productCode}` | `ProductDiscoveryController` | Public registry detail |
| 17 | `GET /api/v1/platform/products/{productCode}/access` | `ProductDiscoveryController` | Per-user access state (200 always) |
| 18 | `POST /api/v1/platform/product-access-requests` | `ProductAccessRequestController` | Authenticated request; honeypot → 202 |
| 19 | `GET /api/v1/platform/product-access-requests/{requestId}` | `ProductAccessRequestController` | Own request only |
| 20 | `POST /api/v1/platform/auth/platform/login` | identity `AuthController` (legacy) | In spec already; listed here because it is the legacy twin of #1 (double-`platform` naming wart, §6) |

Rows 1, 3–19 (18 ops) are absent from the spec by path. Row 2
(`POST /platform/auth/signup`) exists in the spec by path but with the legacy
Bearer contract — the code contract is the cookie-session one (§5.3). Row 20
is present in both. Code platform total = 20 ops; spec platform total = 2.

### 4.2 In spec, apparently not in code (2) — both are parser artifacts

| Method + path | Reality |
|---|---|
| `POST /api/v1/invoice-assistant/invoice-documents` | **Exists** — `InvoiceDocumentController.upload`, written as `@PostMapping(path = …, consumes = MULTIPART_FORM_DATA_VALUE)` (line 54), 201. |
| `GET /api/v1/invoice-assistant/invoice-documents/{documentId}/export` | **Exists** — `InvoiceDocumentController.export`, `@GetMapping(path = …)` (line 147), CSV/JSON attachment. |

Note also `GET|POST /api/v1/invoice-assistant` rows in the *code-only* first-pass
list: these are the `@RequestMapping("/api/v1/invoice-assistant")` roots of
`MeController` (`GET /me` is real) and `InvoiceDocumentJobController`
(`GET /invoice-jobs/{jobId}` is real) — the extractor collapsed the method
path. No bare-root operations exist.

**Verdict: code and spec agree everywhere except the central-platform
operations.** There are no phantom documented endpoints and no undocumented
module endpoints (subject to §4.3).

### 4.3 Required before Phase B freezes the catalog

Re-extract with a parser handling `path =`, `consumes =`, bare mappings, and
multi-line signatures — or generate from a running instance — and re-diff.
Until then, treat per-prefix counts in §1/§8 as ±few.

### 4.4 Spec-internal defects (independent of code)

- **Duplicate tag declarations:** `campaigns` ×2 ("Tenant-scoped campaigns…"
  vs "Campaign launch execution"), `ai` ×2 (consulting vs localboost
  descriptions). 32 declared tags, 30 unique.
- **Used-but-undeclared tags:** `Authentication`, `auth-controller`,
  `contact-controller`, `me-controller`, `health-controller`,
  `readiness-controller` (auto-generated from untagged controllers).
- **Declared-but-unused:** none.
- **OperationIds:** 185 present, **0 duplicates** (springdoc suffixes prevent
  collisions), but **81 match the strict generic pattern**
  (`get|create|update|delete|list|login|register|refresh|logout` with optional
  `_N` suffix; 90 by the looser "handler is a bare verb" definition).
  Unfit for generated clients.
- **Missing summaries:** 5 operations (§3).
- **Responses:** all 185 operations document only `200`. Reality includes
  `201` (creates: consulting register/proposal, localboost register,
  hospitality register, invoice upload, central tenant/invitation creation,
  access-request), `202` (website-audit jobs, invoice extraction, honeypot),
  `204` (logouts, deletes, session revoke). Spec `*/*` content types hide
  real types (`multipart/form-data` upload, `text/csv`, `application/pdf`,
  `text/html` report).
- **Security:** absent entirely (no global, no per-operation).
- **Servers:** single `http://platform-api.fixna.in` ("Generated server url")
  — HTTP, and a host that matches neither `api.platform.fixna.in` (README)
  nor `api.fixna.in` (CI). Phase D: environment-driven servers, HTTPS for prod.
- **Info:** title `Fixna LocalBoost API` describes one product of six.
- **Encoding:** summaries in spec carry the source mojibake (§1.7).


---

## 5. Authentication consolidation map (the critical section)

### 5.1 What exists today — two systems

**System A — central (new, committed `3097f2f`/`983abb1`):**
`identity` module, schema `platform`.
- `CentralAuthController` (`/api/v1/platform/auth`): `POST /login`,
  `POST /signup`, `POST /google` → mint server-side session
  (`SessionService`, SHA-256-hashed token at rest) + `FIXNA_SESSION` cookie
  (HttpOnly, `Lax`, `Secure` in prod, domain `.fixna.in`); `GET /me`;
  `POST /logout` (revoke row **first**, then clear cookie → 204),
  `POST /logout-all`, `GET /sessions`, `POST /sessions/revoke`.
  Idle 30m / absolute 24h / max 10 concurrent (`application.yml:100-113`).
  **There is no central `/refresh`** — the session *is* the credential;
  renewal is sliding activity within absolute timeout. Any `/refresh` in the
  target contract would be a new design decision, not a rename.
- Identity `AuthController` (legacy twin, same base path): `POST
  /platform/login` (Bearer-shaped `AuthResponse` + `Authorization` header,
  **also mints the central cookie**), `POST /legacy/signup` (201).
  The canonical `POST /signup` path belongs to `CentralAuthController`;
  the legacy signup was moved aside to avoid an ambiguous mapping.
- `CentralTenantController`: `POST /tenants` (any authenticated user →
  tenant + OWNER membership + product entitlement, atomically),
  `POST /invitations`, `POST /invitations/accept`, `POST /entitlements`
  (ADMIN+), `GET /access` probe. `CentralAccessService` = 3-layer check
  (ACTIVE membership → effective entitlement → role ≥ min), fail-closed.
- `ProductDiscoveryController` + `ProductAccessRequestController`
  (`/platform/products/**`, `/platform/product-access-requests`).
- `SessionAuthenticationFilter` runs **after** `JwtAuthenticationFilter`;
  **Bearer wins, cookie only if no Bearer auth**. `CookieCsrfFilter`
  Origin-guards cookie-authenticated mutations. Spring CSRF disabled;
  stateless (`SecurityConfig.java:47-59`).
- Frontend: `packages/fixna-auth-client` (`FixnaAuthClient`,
  credentials-include, no token storage) + per-app `src/lib/sso.ts`
  (`globalLogout()` already wired in product shells' logout handlers) +
  `fixna-web` BFF routes (`/api/auth/{login,signup,google,logout,me}` →
  central). **Gap (from `FIXNA_PRODUCT_DISCOVERY_AUDIT.md`): central-login
  plumbing has zero call sites in product *login pages* — shells consume
  `me()`/access for nav, but users still authenticate via module pages.**

**System B — per-module legacy (committed earlier, still prod):** each module
owns `users/tenants/tenant_memberships/refresh_tokens` in its own schema,
own `JwtService`, own register/login/refresh (+logout where present).
Tokens carry `tenantId`+`role` claims, validated fail-closed via
`TenantTokenAuthenticator` SPI (implemented: localboost, consulting).
**Module user UUIDs and central user UUIDs are different rows in different
tables; no linking code exists** (confirmed by `FIXNA_PRODUCT_DISCOVERY_AUDIT.md`
§3.3 and fresh reads below). A central login does **not** currently mint a
module Bearer token, and a module token does not carry central entitlements.
This bridge is the real Phase C work.


### 5.2 Duplicate product-auth inventory (all live, all `permitAll`)

`SecurityConfig.java:68-84` permits every row below. Frontends set
`NEXT_PUBLIC_API_BASE_URL=…/api/v1/{module}` (CI `.github/workflows/ci.yml`)
and call module-relative `/auth/*`.

| Module | Endpoints (code) | Controller / service | Register semantics | Frontend consumer | Central replacement | Proposed action |
|---|---|---|---|---|---|---|
| **localboost** | `POST /auth/register` (201), `/login`, `/refresh`, `/logout` (204) | `localboost/auth/AuthController` + `AuthService` | Module user **+ tenant + OWNER**, Bearer pair | `localboost-web/src/lib/auth-api.ts:57,62,73,84` | Central signup/login (cookie) → `POST /platform/tenants` → module credential (§5.4 TBD) | **Migrate, then deprecate/remove.** |
| **consulting** (staff) | `POST /auth/register` (201), `/login`, `/refresh`, `/logout` (204) | `consulting/identity/auth/AuthController` + `AuthService` | Module user **+ tenant (`CONSULTING_WORKSPACE`) + `CONSULTANT_ADMIN`**, Bearer pair | `consulting-web/src/lib/auth-api.ts:51,56,67,76` (logout already calls central `globalLogout()` first) | Same central trio; role assignment via onboarding/entitlement | **Migrate, then deprecate/remove.** `login` picks tenant admin-first across memberships — needs explicit tenant selection (§5.5). |
| **consulting portal** | `POST /portal/auth/login`; refresh via staff `POST /auth/refresh` | `PortalAuthController` → `AuthService.portalLogin` | **Same consulting `users` row**; requires `ClientPortalMembership(clientId,userId)`; JWT carries **`clientId` claim** + portal role; refresh row stores `clientId`, re-checks membership | `consulting-web/src/lib/portal-api.ts:105` (login), `:114` (refresh) | **None yet** — portal is a *restricted* (client-scoped) identity; central cookie is full identity. §5.6. | **Investigate (Phase B). Do not remove.** |
| **hospitality** | `POST /auth/register` (201), `/login`, `/refresh`; `GET /me` | `hospitality/auth/AuthController` (**logic inline in controller** — violates thin-controller rule) + `MeController` | Tenant (`HOSPITALITY`) + user + `TENANT_OWNER`; JWT `tid` claim, **no `jti`** | `hospitality-web/src/lib/auth-context.tsx:82,98,127`; `api-client.ts:75` (two client stacks) | Central trio + onboarding. **No domain endpoints yet** (auth + `/me` only) | **Migrate, then deprecate/remove.** Lowest-risk module. |
| **website-audit** | `POST /auth/register`, `/login`, `/refresh`; `GET /me` | `websiteaudit/auth/AuthController` + `MeController` | Module-local tenant+owner | `website-audit-web/src/lib/api-client.ts:88` refresh (+login family; verify Phase B) | Central trio + onboarding | **Migrate, then deprecate/remove.** |
| **invoice-assistant** | `POST /auth/register`, `/login`, `/refresh`; `GET /me` | `invoiceassistant/auth/*` | Module-local tenant+owner | `invoice-assistant-web/src/lib/invoice-api.ts:31,36`; `api-client.ts:88` | Central trio + onboarding | **Migrate, then deprecate/remove.** |

Plus the central legacy twin (System A): `POST /platform/auth/platform/login`
and `POST /platform/auth/legacy/signup` — **deprecate after Bearer clients
migrate to `POST /platform/auth/login|signup`** (fixna-web BFF already
targets the central cookie endpoints).

**Specification note:** spec tags website-audit/hospitality/invoice-assistant
auth as `Authentication`, localboost/consulting as `auth` — one surface, two
spellings. All collapse into `Platform - Authentication` in Phase D.

### 5.3 The `/platform/auth/signup` collision (must-fix in Phase B)

The attached spec documents `POST /api/v1/platform/auth/signup` with the
**legacy Bearer contract** (`SignupRequest{name,email,password}` →
`AuthResponse{accessToken,…}`), but at HEAD that path is served by
`CentralAuthController` with `CentralAuthDtos.SignupRequest{name,email,
password,returnTo?}` → `SessionAuthResponse{success,user,redirectUrl,
message}` + `Set-Cookie`. The legacy handler now lives at `/legacy/signup`
with 201. **Any client generated from the attached spec is wrong for this
path.** Phase B decision: keep canonical path + cookie contract (recommended
— matches `fixna-web` BFF and `fixna-auth-client`), regenerate docs, treat
spec-generated clients as stale.

Same for login: canonical `POST /platform/auth/login` (cookie,
`SessionAuthResponse`) vs legacy `POST /platform/auth/platform/login`
(Bearer header + body). Two login paths for one identity is what Phase C
collapses to one (after Bearer-client audit).

### 5.4 The missing bridge (Phase C design input, not Phase A decision)

Today central identity (cookie) ⊥ module identities (Bearer): module
services enforce `TenantContext` from module JWT claims; central services
enforce entitlements from `platform.*`. Per brief §2.3, Phase C must pick
**one** composition:

- **(i) Session-exchange:** central cookie → short-lived module-scoped token
  minted after `CentralAccessService` check (keeps module `TenantContext`
  machinery; adds an exchange endpoint).
- **(ii) Cookie-native modules:** module filters accept the central session
  and resolve tenant/role from `platform.*` + module membership link.
- **(iii) Identity linking:** on central login, lazily link/create module
  user rows; module Bearer remains the operational credential.

Each has different revocation semantics (global logout must kill module
access in all cases). **This is the single most important Phase B decision;
do not guess in code.** Start from `FIXNA_PRODUCT_DISCOVERY_ARCHITECTURE.md`.


### 5.5 Register = user + tenant + membership + tokens (do not just delete)

Verified in code (consulting `AuthService.register:74-106`, hospitality
`AuthController.register:57-96`, others by contract): every product
`register` atomically creates module user, module tenant, OWNER/ADMIN
membership, and issues a Bearer pair. Migration must split into: central
`POST /platform/auth/signup` (identity only) → authenticated
`POST /platform/tenants {tenantName?, productCode}` (central tenant+OWNER+
entitlement — exists) → **module workspace provisioning linked to the
central tenant/user** (the §5.4 bridge) → module credential/session
establishment. Existing module accounts must keep working (§5.7).

Also verified: consulting `login` silently picks one membership (admin-first,
then oldest) — under central multi-tenant identity this ambiguity must
become explicit tenant selection.

### 5.6 Client portal identity model (investigated per brief §5.3)

Findings (`consulting/identity/auth/AuthService.java:147-225`,
`ConsultingTenantTokenAuthenticator.java:43-58`, `portal-api.ts`):

- Portal users **are rows in the same consulting `users` table** as staff
  (same email/password check; `portalLogin` differs only by requiring a
  `ClientPortalMembership` for the supplied `clientId`).
- Portal JWT carries `clientId` claim; authenticator resolves role from
  portal membership (`CLIENT_ADMIN`/`CLIENT_USER`) **and fail-closes if the
  portal membership was revoked** — on login *and on refresh* (refresh row
  stores `clientId`). Portal reads (`PortalController`) are scoped by that
  claim. This is a legitimate restricted-identity design, not an accidental
  duplicate login.
- Frontend uses a **separate Axios client + separate storage keys**
  (`fixna.portal.refreshToken`) precisely so portal and staff sessions don't
  clobber each other.
- **There is no portal `register`/`logout`** — memberships are granted by
  staff (`POST /clients/{id}/portal-memberships`,
  `ClientPortalMembershipRequest{userId, role}` — referencing the
  *consulting-module* `userId`).

**Recommendation (Phase B to confirm):** keep the portal credential model,
but plan its migration onto central identity: portal users become central
users with a client-scoped entitlement/role; portal login becomes central
login + portal-context exchange (or scoped session), preserving `clientId`
claim semantics and revoke-on-refresh behaviour. **Do not remove
`/portal/auth/login` in Phase C until the portal user lifecycle is
migrated.** Open question for owner: should portal users be full Fixna
users (visible in `/platform/auth/me`) or intentionally invisible externals?

### 5.7 Account continuity

Seed migrations create `fixnainfo@gmail.com` per module schema with a
**61-char placeholder BCrypt string** (not a valid 60-char hash —
`known-quirks.md`), i.e. seeded module rows cannot password-login today.
Real user counts per module store are unknown from code alone — **Phase B
gate: query each schema's `users` table (counts, overlap by email with
`platform.users`) before choosing data-migration vs. lazy-link strategy.**
No database change is proposed in Phase A.


---

## 6. Product ownership verification (brief §4)

All six prefixes are **real, separately-owned products/modules** — none is a
mis-prefixed fragment of another. Evidence: one package tree per module
(`in.fixna.platform.<module>`), one PostgreSQL schema + Flyway history per
module, one Next.js app per module, CI builds each web with its own
`NEXT_PUBLIC_API_BASE_URL=https://api.fixna.in/api/v1/{module}`.

| Prefix | Owner module | Schema | Web | Verdict |
|---|---|---|---|---|
| `/api/v1/platform/**` | `identity` (+`contact` for `/contact`) | `platform` | `fixna-web` (+ all product shells via SSO) | Shared platform capability. Correctly **not** product-prefixed. |
| `/api/v1/localboost/**` | `localboost` | `localboost` | `localboost-web` | Keep. |
| `/api/v1/consulting/**` | `consulting` | `consulting` | `consulting-web` | Keep. Consulting web embeds website-audit views, but the standalone **Website Audit product** is separate with its own store — consulting UI pages do not make `/website-audit` a consulting sub-API. Phase B: verify consulting-web calls to `/website-audit/*` are HTTP cross-module only (legal) and never table-sharing. |
| `/api/v1/website-audit/**` | `websiteaudit` | `websiteaudit` | `website-audit-web` | Keep as its own product. Needs its own tag group (brief §4 lists only Platform/LocalBoost/Consulting/Hospitality; Website Audit + Invoice Assistant are real products — Phase B proposal). |
| `/api/v1/invoice-assistant/**` | `invoiceassistant` | `invoiceassistant` | `invoice-assistant-web` | Keep as its own product (PDF extraction workflow distinct from consulting `invoices` billing records; consulting-web also embeds an intake UI — same cross-module verification as above). |
| `/api/v1/hospitality/**` | `hospitality` | `hospitality` | `hospitality-web` | Keep. **Auth + `/me` only — no domain endpoints exist.** Swagger = `Hospitality - Authentication` (legacy, to retire) + `Hospitality - Users`; do not invent domain tags. |
| `/api/v1/contact` | `contact` | `platform` | `fixna-web` | Shared public surface. Proposed tag `Platform - Contact`. |
| `/api/v1/health/**` | `common` | — | probes | System. Module health copies also exist (`/localboost/health`, `/consulting/health`, …) — legacy standalone-era duplicates; canonical = shared `/api/v1/health{,/ready}`. **⚠️ Correction (verified): the module copies are NOT in the `permitAll` list — only `/api/v1/health/**` is public — so `/localboost/health` and `/consulting/health` currently require authentication and cannot serve as liveness probes.** Propose: permitAll + deprecate the duplicates in Phase B after probe-consumer check, or make the shared probe the only documented one. |

**No route requires re-prefixing on ownership grounds.** The one naming
oddity worth a Phase B decision is legacy `POST
/platform/auth/platform/login` (double `platform`) — an artifact of avoiding
an ambiguous mapping during consolidation; collapses away with §5.3.

Naming consistency (all `Keep` unless flagged): resources are plural and
consistent (`businesses`, `campaigns`, `leads`, `clients`, `proposals`,
`invoices`, `meetings`, `projects`, `engagements`, `services`,
`testimonials`, `website-audits`, `invoice-documents`). Action POSTs
(`…/launch`, `…/transitions`, `…/send|approve|reject|cancel`, `…/post`,
`…/extract`, `…/confirm`, `…/summarize`, `…/suggest*`, `…/jobs/{id}/cancel`)
represent real business transitions — **retain per brief §7.2**. `PUT` is
used for full updates (not `PATCH`; spec has a single `PATCH`). `DELETE`
returns `204` in several controllers while spec says `200` — Phase D aligns
docs to code per-endpoint, no blanket fix.


---

## 7. Security & API-quality findings (brief §§8–10)

### 7.1 Authentication (as implemented)

Filter order (`SecurityConfig.java:52-59`): `RequestId → SecurityHeaders →
Jwt (Bearer) → Session (cookie, only if Bearer absent) → CookieCsrf
(Origin check on cookie mutations)`. Stateless; Spring Security CSRF off
(replaced by `CookieCsrfFilter`); CORS `withDefaults()`. `permitAll` =
platform signup/login/google (+legacy twins), all per-module
register/login/refresh, portal login, `/consulting/public/**`, `/contact`,
`/platform/products{,/*}`, Razorpay webhook, health/actuator/swagger.
Everything else under `/api/v1/**` authenticated; `anyRequest().denyAll()`.

**Documentation consequence (Phase D):** two schemes must be declared —
`bearerAuth` (JWT; current product webs) and `sessionCookie`
(`FIXNA_SESSION`; central SSO) — with per-operation security: public ops
`security: []`, webhook op signed-header scheme, protected ops requiring
cookie-or-bearer. OAuth2 authorization-code flow must **not** be documented:
Google is an ID-token POST verified against JWKS (`GoogleTokenVerifier`),
not a redirect flow in this API.

### 7.2 Authorization (as implemented — do not over-claim in docs)

- **Consulting:** real permission enforcement — `Role → RolePermissions →
  ~20 Permission`s via `TenantContext.requirePermission(...)` in services
  (e.g. `CLIENT_VIEW`/`CLIENT_MANAGE`, `PROJECT_VIEW`/`PROJECT_MANAGE`,
  `TASK_*`, `AI_USE`). Strongest module.
- **LocalBoost:** membership-role based (`MembershipRole`: TENANT_OWNER/
  ADMIN/MARKETING_*/VIEWER/AGENCY_*), fail-closed authenticator; plan limits
  via billing. Admin endpoints (`/admin/**`) are INTERNAL-gated.
- **WebsiteAudit + InvoiceAssistant:** `TenantContext.hasPermission(Permission)`
  **returns `true` unconditionally** (`known-quirks.md`, re-verified by
  search) — permission enums exist (`WEBSITE_AUDIT_VIEW/MANAGE`,
  `INVOICE_MANAGE/VIEW`, `AI_USE`) and services call
  `requirePermission(...)`, but the check is a stub. Docs must not claim
  fine-grained authorization there until fixed (Phase E candidate; behaviour
  change, needs tests).
- **Central:** `CentralAccessService` 3-layer (membership → entitlement →
  role) fail-closed for tenant/invitation/entitlement ops. ⚠️ `GET
  /platform/access` **without `tenantId`** returns `hasAccess = (any
  membership exists)`, `roleCode=null`, `entitled=false` — weak semantics
  already flagged in `FIXNA_PRODUCT_DISCOVERY_AUDIT.md:89`. The per-product
  `GET /platform/products/{code}/access` is the correct probe; deprecate or
  fix `/access` in Phase B/E.
- **Entitlement gating of product APIs:** central entitlements exist
  (`platform.*`), but **module APIs do not consult them** — module access
  today = module membership. Brief §2.3 target (entitlement required for
  product operation) is **not yet implemented end-to-end**; Phase D docs must
  describe current behaviour, and Phase C/E must decide the enforcement
  point (with §5.4 bridge). Do not publish docs implying a valid session
  alone grants product access.
- **Tenant isolation:** tenant scope from JWT/`TenantContext`, services query
  `findByTenantId…`, cross-tenant IDs → 404/`FORBIDDEN` (portal authenticator
  403s revoked membership). No client-supplied tenant trusted — consistent
  with spec description. Spot-verified in consulting/localboost services.
- **Client-supplied tenant/member IDs** appear only where re-validated
  server-side (central invitations/entitlements, localboost admin plan/audit
  — INTERNAL only). No finding of trusting them.


### 7.3 Dangerous operations inventory (all currently authenticated; docs must say so)

| Operation class | Endpoints (examples) | Current guard | Phase E note |
|---|---|---|---|
| Hard delete | IA `DELETE …/invoice-documents/{id}`, business/campaign delete | Auth + module permission (IA stub! §7.2) | Audit + permission fix |
| Payment recording | consulting `POST /invoices/{id}/payments` | Auth; `ManualPaymentProvider` (recording only, no gateway) | Docs explicit: no charge occurs |
| Invoice approve/post | IA `…/approve`, `…/post` (confidence gate) | Auth; low-confidence blocks approve | IA `hasPermission` stub |
| Proposal approve/reject/send | consulting proposals lifecycle | Auth + `PROPOSAL_*` perms | — |
| Campaign launch/execute | localboost `…/campaigns/{id}/launch`, transitions | Auth + role; **adapters are mocks — no real spend** | Docs must state mock execution |
| Tenant plan change | localboost `PUT /admin/tenants/{id}/plan` | INTERNAL admin | Prod docs disabled anyway |
| Connection credentials | localboost `platform-connections` (mock mode: no credentials stored) | Auth | — |
| Document download URLs | IA `…/download-url` (15m default TTL) | Auth + `INVOICE_MANAGE` check in controller | ⚠️ URL targets `/api/v1/files/download` — **no such endpoint** (both IA and consulting `LocalFileStorage` emit it). Streamed `…/content` works. Fix endpoint or stop emitting URLs (Phase E). |
| Extraction approve | IA `…/approve` | Auth; confidence gate | — |
| Demo seeding | localboost analytics `seedDemo` | Auth (verify role in Phase E) | Ensure non-prod or admin-gated |
| Session revocation | central `sessions/revoke`, `logout-all` | Own sessions only (ownership re-checked) | Good pattern; keep |

### 7.4 Webhook (Razorpay) — verified good, one config wart

`POST /api/v1/localboost/billing/webhooks/razorpay`
(`RazorpayWebhookController`): `permitAll` in `SecurityConfig:94` (the
`known-quirks.md` "blocked by auth" note is **stale** — fixed), HMAC
signature verified before parsing (`verifyWebhookSignature`), event-id
idempotency via `webhook_events` unique (`existsByEventId` → 200 duplicate),
processing failures → 500 with error recorded. Document with signature-header
security (`X-Razorpay-Signature`), **never** user session. Wart: provider
binds `${razorpay.*}` while canonical config is `fixna.razorpay.*` — YAML now
aliases both (`application.yml:118-138`); Phase E should collapse to one
prefix in code. Also `payment.captured/failed` handlers are log-only stubs.

### 7.5 Errors, pagination, responses

- **Errors:** single envelope `ApiError{timestamp,status,code,message,path,
  requestId}` (`fixna-platform-common`), `GlobalExceptionHandler` maps
  `FixnaException` (code+status carried per-throw — codes are per-module
  strings, e.g. `INVALID_CREDENTIALS`, `NO_MEMBERSHIP`, `EMAIL_TAKEN`),
  bean validation → `400 VALIDATION_FAILED` with `field: message` joins,
  unknown → `500 INTERNAL_ERROR` generic. **No `details[]`, no `traceId`
  field** — `requestId` is the correlation id. Phase D: reference this schema
  from every error response; do not invent the brief's suggested shape over
  it. Caveat: a few controllers return ad-hoc bodies (legacy platform login
  failure → `AuthResponse{success:false,message}` with 401/400) — inventory
  in Phase D, normalise carefully (fixna-web BFF may depend on it).
- **Pagination:** three shapes in the wild — (a) `{items,page,size,
  totalElements,totalPages}` (localboost leads/audit, consulting
  `PageResponse`, IA extractions search); (b) Spring-style `PageResponse{
  content,page,size,totalElements,totalPages}` (IA documents/extractions
  list — `content` vs `items` inconsistency!); (c) unpaginated `List<…>` for
  most consulting/localboost/WA lists (bounded by tenant + filters in
  practice). Known bug: IA `InvoiceDocumentService.list()` ignores
  `Pageable`, loads all tenant rows, hardcodes `totalPages=1` — while its
  extraction *search* paginates correctly. Size clamps exist (~50 WA/IA,
  ≤100 leads). Phase D/E: document per-endpoint truth; standardise shape
  only with frontend migration (frontends already parse both `items` and
  `content` — see `invoice-documents-api.ts`, `invoice-api.ts` zod schemas).
- **Status codes in code** (to be documented per-op in Phase D): 200 reads,
  201 creates/uploads/tenant/invitation/access-request, 202 async jobs +
  honeypot-accept, 204 logout/delete/session-revoke, 400 validation,
  401 bad credentials/refresh, 403 no-membership/revoked, 404 cross-tenant/
  absent, 409 email-taken/state conflicts, 429 rate-limit filters. `422`
  appears unused — do not document.

### 7.6 Encoding

Mojibake is **in the Java sources** (double-encoded UTF-8 em-dashes in
`@Operation`/Javadoc/comments across consulting, localboost, and worst in
invoiceassistant: triple-encoded). Affects generated summaries/descriptions
and at least one user-visible string (`AiSuggestionResponse.ADVISORY_DISCLAIMER`,
mock AI suggestion text). Fix = source cleanup (Phase D), then regenerate.
Search pattern for Phase D: `Ã`, `â€`, `ƒÂ`.

### 7.7 Metadata / servers

Prod profile disables springdoc entirely (good). Server URL in spec is the
built-in springdoc default from request host — HTTP `platform-api.fixna.in`
matches no documented deployment (`api.platform.fixna.in` per README,
`api.fixna.in` per CI). Phase D: set `servers` explicitly per profile
(local `http://localhost:8080`, prod `https://…` via env; never hardcode
internal hostnames beyond the public API host).


---

## 8. Endpoint inventory — full per-endpoint table (203 operations)

Source: independent re-extraction from all 50 *Controller.java files (handles @XMapping(path = ...), consumes = ..., bare mappings, multi-line signatures — closing the former parser caveat), diffed against the attached spec. Auth column derived from SecurityConfig.java:60-105 permitAll list (27 public); all other /api/v1/** rows require authentication. Permission detail per module is in §7.2; the full frontend-consumer map is Appendix C.

| Method | Path | Controller | Proposed tag (Phase B) | Auth (SecurityConfig) | Tag today | In attached spec | Duplicate status | Proposed action |
|---|---|---|---|---|---|---|---|---|
| POST | `/api/v1/consulting/ai/clients/{id}/summarize` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/ai/meetings/suggest-agenda` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/ai/proposals/suggest` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/ai/website/suggest-copy` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/auth/login` | AuthController | Consulting - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/consulting/auth/logout` | AuthController | Consulting - Authentication (legacy) | authenticated | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/consulting/auth/refresh` | AuthController | Consulting - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/consulting/auth/register` | AuthController | Consulting - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/consulting/clients` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{clientId}/engagements` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients/{clientId}/engagements` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{id}` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| PUT | `/api/v1/consulting/clients/{id}` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{id}/contacts` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients/{id}/contacts` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{id}/portal-memberships` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients/{id}/portal-memberships` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/engagements/{id}` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| PUT | `/api/v1/consulting/engagements/{id}` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| POST | `/api/v1/consulting/engagements/{id}/transition` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| GET | `/api/v1/consulting/health` | HealthController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/consulting/health/ready` | ReadinessController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/consulting/invoices` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| GET | `/api/v1/consulting/invoices/{id}` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| PUT | `/api/v1/consulting/invoices/{id}` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/cancel` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/lines` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| DELETE | `/api/v1/consulting/invoices/{id}/lines/{lineId}` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| GET | `/api/v1/consulting/invoices/{id}/payments` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/payments` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/send` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| GET | `/api/v1/consulting/meetings` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| POST | `/api/v1/consulting/meetings` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| GET | `/api/v1/consulting/meetings/{id}` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| PUT | `/api/v1/consulting/meetings/{id}` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| POST | `/api/v1/consulting/meetings/{id}/transition` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| POST | `/api/v1/consulting/milestones/{id}/transition` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/portal/auth/login` | PortalAuthController | Consulting - Client Portal (auth) | public | portal-auth | yes | Duplicate auth impl | Investigate (Phase B); keep |
| GET | `/api/v1/consulting/portal/invoices` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/invoices/{id}` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/me` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/meetings` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/projects` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/proposals` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/proposals/{id}` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| POST | `/api/v1/consulting/portal/proposals/{id}/approve` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| POST | `/api/v1/consulting/portal/proposals/{id}/reject` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/profile` | ProfileController | Consulting - Profile | authenticated | profile | yes | Unique | Keep |
| PUT | `/api/v1/consulting/profile` | ProfileController | Consulting - Profile | authenticated | profile | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects/{id}` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| PUT | `/api/v1/consulting/projects/{id}` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects/{id}/milestones` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects/{id}/milestones` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects/{id}/tasks` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects/{id}/tasks` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects/{id}/transition` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/proposals` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| GET | `/api/v1/consulting/proposals/{id}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| PUT | `/api/v1/consulting/proposals/{id}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/approve` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/cancel` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/items` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| DELETE | `/api/v1/consulting/proposals/{id}/items/{itemId}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| PUT | `/api/v1/consulting/proposals/{id}/items/{itemId}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/reject` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/send` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| GET | `/api/v1/consulting/public/sites/{slug}` | PublicWebsiteController | Consulting - Client Portal (public) | public | public-website | yes | Unique | Keep |
| GET | `/api/v1/consulting/services` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| POST | `/api/v1/consulting/services` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| GET | `/api/v1/consulting/services/{id}` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| PUT | `/api/v1/consulting/services/{id}` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| PUT | `/api/v1/consulting/tasks/{id}` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/tasks/{id}/transition` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/testimonials` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| POST | `/api/v1/consulting/testimonials` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| DELETE | `/api/v1/consulting/testimonials/{id}` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| GET | `/api/v1/consulting/testimonials/{id}` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| PUT | `/api/v1/consulting/testimonials/{id}` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| POST | `/api/v1/hospitality/auth/login` | AuthController | Hospitality - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/hospitality/auth/refresh` | AuthController | Hospitality - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/hospitality/auth/register` | AuthController | Hospitality - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/hospitality/me` | MeController | Hospitality - Authentication (legacy) | authenticated | Authentication | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/auth/login` | AuthController | Invoice Assistant - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/invoice-assistant/auth/refresh` | AuthController | Invoice Assistant - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/invoice-assistant/auth/register` | AuthController | Invoice Assistant - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/invoice-assistant/invoice-documents` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| DELETE | `/api/v1/invoice-assistant/invoice-documents/{documentId}` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/approve` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}/content` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/download-url` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}/export` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/extract` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}/extraction` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/fields/{fieldId}/confirm` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/post` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/reject` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-extractions/search` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-jobs/{jobId}` | InvoiceDocumentJobController | Invoice Assistant - Invoice Jobs | authenticated | invoice-jobs | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/me` | MeController | Invoice Assistant - Authentication (legacy) | authenticated | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/localboost/admin/audit` | AuditController | LocalBoost - Audit | authenticated | audit | yes | Unique | Keep |
| GET | `/api/v1/localboost/admin/tenants` | AdminController | LocalBoost - Platform Administration (module) | authenticated | admin | yes | Unique | Keep |
| GET | `/api/v1/localboost/admin/tenants/{tenantId}/members` | AdminController | LocalBoost - Platform Administration (module) | authenticated | admin | yes | Unique | Keep |
| PUT | `/api/v1/localboost/admin/tenants/{tenantId}/plan` | AdminController | LocalBoost - Platform Administration (module) | authenticated | admin | yes | Unique | Keep |
| POST | `/api/v1/localboost/ai/recommendations` | AiController | LocalBoost - AI Assistance | authenticated | ai | yes | Unique | Keep |
| GET | `/api/v1/localboost/analytics/campaigns/{campaignId}` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| POST | `/api/v1/localboost/analytics/campaigns/{campaignId}/metrics` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| GET | `/api/v1/localboost/analytics/dashboard` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| POST | `/api/v1/localboost/analytics/demo-seed` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| GET | `/api/v1/localboost/audit` | AuditController | LocalBoost - Audit | authenticated | audit | yes | Unique | Keep |
| POST | `/api/v1/localboost/auth/login` | AuthController | LocalBoost - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/auth/logout` | AuthController | LocalBoost - Authentication (legacy) | authenticated | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/auth/refresh` | AuthController | LocalBoost - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/auth/register` | AuthController | LocalBoost - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/billing/webhooks/razorpay` | RazorpayWebhookController | LocalBoost - Integrations - Razorpay Webhooks | public | billing-webhooks | yes | Unique | Keep |
| GET | `/api/v1/localboost/businesses` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| POST | `/api/v1/localboost/businesses` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| POST | `/api/v1/localboost/businesses/{businessId}/leads` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/businesses/{id}` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| GET | `/api/v1/localboost/businesses/{id}` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| PUT | `/api/v1/localboost/businesses/{id}` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| GET | `/api/v1/localboost/businesses/{id}/locations` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| POST | `/api/v1/localboost/businesses/{id}/locations` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{campaignId}/audiences` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{campaignId}/audiences` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{campaignId}/audiences/{audienceId}` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{campaignId}/audiences/{audienceId}` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{campaignId}/creatives` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{campaignId}/creatives` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{campaignId}/creatives/{creativeId}` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{campaignId}/creatives/{creativeId}` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{campaignId}/geo-targets` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{campaignId}/geo-targets` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{campaignId}/geo-targets/{targetId}` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{campaignId}/geo-targets/{targetId}` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{id}` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{id}` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{id}` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{id}/channels` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{id}/channels` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/execute-launch` | CampaignLaunchController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/launch` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{id}/offers` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/offers` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/transitions` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/health` | HealthController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/localboost/health/ready` | ReadinessController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/localboost/leads` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/leads/{id}` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| GET | `/api/v1/localboost/leads/{id}` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| PATCH | `/api/v1/localboost/leads/{id}/status` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| GET | `/api/v1/localboost/platform-connections` | PlatformConnectionController | LocalBoost - Advertising Connections | authenticated | platform-connections | yes | Unique | Keep |
| POST | `/api/v1/localboost/platform-connections` | PlatformConnectionController | LocalBoost - Advertising Connections | authenticated | platform-connections | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/platform-connections/{platform}` | PlatformConnectionController | LocalBoost - Advertising Connections | authenticated | platform-connections | yes | Unique | Keep |
| GET | `/api/v1/localboost/subscriptions/current` | BillingController | LocalBoost - Subscriptions | authenticated | subscriptions | yes | Unique | Keep |
| POST | `/api/v1/localboost/tenants` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| GET | `/api/v1/localboost/tenants/current` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| GET | `/api/v1/localboost/tenants/current/members` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/tenants/current/members/{userId}` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| POST | `/api/v1/contact` | ContactController | Platform - Contact | public | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/platform/access` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Fix or deprecate (weak branch) |
| POST | `/api/v1/platform/auth/google` | CentralAuthController | Platform - Authentication | public | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/legacy/signup` | AuthController | Platform - Authentication (legacy) | authenticated | *(none)* | **no — stale** | Duplicate (legacy twin) | Deprecate legacy twin |
| POST | `/api/v1/platform/auth/login` | CentralAuthController | Platform - Authentication | public | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/logout` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/logout-all` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| GET | `/api/v1/platform/auth/me` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/platform/login` | AuthController | Platform - Authentication (legacy) | public | *(none)* | yes | Duplicate (legacy twin) | Deprecate legacy twin |
| GET | `/api/v1/platform/auth/sessions` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/sessions/revoke` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/signup` | CentralAuthController | Platform - Authentication | public | *(none)* | path yes, **wrong contract** | Canonical central | Keep canonical; regenerate docs |
| POST | `/api/v1/platform/entitlements` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/invitations` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/invitations/accept` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/product-access-requests` | ProductAccessRequestController | Platform - Products/Product Access | authenticated | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/product-access-requests/{requestId}` | ProductAccessRequestController | Platform - Products/Product Access | authenticated | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/products` | ProductDiscoveryController | Platform - Products/Product Access | public | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/products/{productCode}` | ProductDiscoveryController | Platform - Products/Product Access | public | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/products/{productCode}/access` | ProductDiscoveryController | Platform - Products/Product Access | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/tenants` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/health` | HealthController | System - Health/Readiness | public | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/health/ready` | HealthController | System - Health/Readiness | public | *(none)* | yes | Unique | Keep |
| POST | `/api/v1/website-audit/auth/login` | AuthController | Website Audit - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/website-audit/auth/refresh` | AuthController | Website Audit - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/website-audit/auth/register` | AuthController | Website Audit - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/website-audit/me` | MeController | Website Audit - Authentication (legacy) | authenticated | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/jobs` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits/jobs` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/jobs/{id}` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits/jobs/{id}/cancel` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/{id}` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits/{id}/fixes` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/{id}/report` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |

**Unused/legacy controllers:** module `HealthController`/`ReadinessController`
copies under localboost + consulting (canonical shared ones exist) —
candidates for removal after probe-consumer check. No wholly orphan
controller found. Hospitality domain controllers: none exist (scaffold only).


---

## 9. Recommendations & Phase B decisions needed (approval gate)

**No code changes until these are answered.** Ordered by blast radius:

1. **[D-Auth-Bridge] Central↔module credential composition** (§5.4):
   session-exchange vs cookie-native vs identity-linking. *Owner: architecture sign-off.*
2. **[D-Canonical-Paths]** Confirm canonical auth paths =
   `POST /platform/auth/{signup,login,google}`, `GET /platform/auth/me`,
   `POST /platform/auth/logout{,-all}`, `GET /platform/auth/sessions`,
   `POST /platform/auth/sessions/revoke`; **no `/refresh`, no `/register`**
   (cookie session is the credential; "signup" replaces "register" as path
   word only — invisible to users). Legacy twins (`/platform/login`,
   `/legacy/signup`) → deprecate with sunset date after client audit.
3. **[D-Product-Tags]** Approve tag groups including the two products the
   brief omits: `Website Audit - …`, `Invoice Assistant - …` (evidence:
   §6), plus `Platform - Contact`,
   `Integrations - Razorpay Webhooks` (brief §E shared tag; endpoint stays
   under `/localboost/billing/webhooks`, tag ≠ path),
   `System - Health`/`System - Readiness` covering shared health.
4. **[D-Portal]** Portal identity future (§5.6): full Fixna users with
   client-scoped entitlement (recommended) vs permanently separate portal
   credential. Product decision; blocks portal timeline only.
5. **[D-Data]** Module→central account linking strategy after §5.7 DB counts
   (lazy link by email vs one-time migration). No DB change without this.
6. **[D-Health-Dups]** Confirm probe consumers, then remove module health
   duplicates; keep `/api/v1/health{,/ready}` canonical.
7. **[D-Access-Probe]** Fix or deprecate `GET /platform/access` no-tenantId
   branch; standardise shells on `/platform/products/{code}/access`.
8. **[D-IA-Download]** Fix `/api/v1/files/download` (implement signed-token
   download in IA + consulting file storage) or remove URL emission.
   Also `hasPermission` stubs (WA/IA) — fix is behaviour-changing; schedule
   in Phase E with tests, document honestly until then.

**Proposed Phase B outputs** (next step, still no destructive code):
`FIXNA_API_PRODUCT_GROUPING.md` (tag map per controller),
`FIXNA_CENTRAL_AUTHENTICATION_API.md` (canonical contract + per-module
migration mapping + bridge design), regenerated exact endpoint catalog,
then Phase C frontend migration → deprecate → remove, Phase D OpenAPI
annotation/config pass + regeneration + validator, Phase E consistency/
security fixes, Phase F regression. Each phase gated on tests
(`npm run test:platform-api` + per-app builds in
`.agents/skills/fixna-ecosystem-map/references/service-matrix.md`).

**Baseline gate before Phase C:** run `npm run test:platform-api` on
`983abb1` and record results (not run in Phase A by instruction).

---

### Appendix A — Frontend auth consumer inventory (verified by search)

| Web | Still calls module auth | Already central |
|---|---|---|
| `localboost-web` | `lib/auth-api.ts` register/login/refresh/logout → `/auth/*` (module Bearer) | `sso.ts` `globalLogout()` wired |
| `consulting-web` | `lib/auth-api.ts` register/login/refresh/logout; `lib/portal-api.ts` portal login+refresh | logout calls central first (`auth-api.ts:75`) |
| `hospitality-web` | `auth-context.tsx` login/register/refresh (fetch); `api-client.ts` axios refresh (parallel stack) | `sso.ts` present |
| `website-audit-web` | `api-client.ts` refresh (+login family) | `sso.ts` present |
| `invoice-assistant-web` | `invoice-api.ts` login/register; `api-client.ts` refresh | `globalLogout()` in dashboard (`page.tsx:80`) |
| `fixna-web` | — (BFF only) | BFF → central cookie endpoints; `lib/auth-client.ts` → BFF `/api/auth/*` |

Base URLs: every product web resolves `NEXT_PUBLIC_API_BASE_URL` to
`…/api/v1/{module}` (CI) with legacy-value upgrading in `api-client.ts` /
`api-base.ts` — module login pages therefore cannot be repointed by env var
alone; the *calls* must move to absolute central paths (or the shared
`fixna-auth-client`). `packages/fixna-auth-client` already implements
login/signup/google/me/logout/logout-all/access/createTenant/acceptInvitation
with `credentials:"include"` — Phase C is mostly adoption, not new client code.

### Appendix B — Spec defects quick reference

185 ops · 140 paths · 121 schemas · 0 security schemes · 185× `200`-only ·
81 strict-generic operationIds (90 loose) · 2 duplicate tag names ·
36 tags used (32 declared + 6 auto-generated) · 5 missing summaries ·
5 mojibake summaries · title/servers wrong ·
18 central ops absent by path + 1 wrong-contract path (stale snapshot, §4.1).

### Appendix C — Reconciliation of draft counts (this continuation)

The first-pass draft (§2, §8 summary, §1.3) reported 51 controllers and a
parser caveat. The independent re-extraction in this continuation (50
`*Controller.java` files; parser handling `path =`, `consumes =`, bare
mappings, multi-line signatures) **reproduces every load-bearing number**:
203 code operations, 185 spec operations, 18 code-only (all Platform),
0 spec-only, 0 explicit `operationId`s, 0 handler-name failures, 0
`ANY`-method mappings, 0 duplicate (method,path) pairs in code. Corrections
folded into the body: **50 controllers** (the 51st was an extraction artifact),
**81 strict-generic operationIds**, and the module-health `permitAll` finding
(§6 table). Per-module operation counts from the verified extraction:
consulting 83, localboost 61, platform 21 (20 `/platform/**` + `/contact`),
invoice-assistant 19, website-audit 13, hospitality 4, system 2 = **203**.
27 operations are `permitAll` (public) per `SecurityConfig`; the proposed
actions tally: 177 Keep, 17 migrate-to-central (per-module auth), 2 legacy
twins, 4 health duplicates, 1 portal investigate, 1 weak access probe,
1 canonical-signup/regenerate.

