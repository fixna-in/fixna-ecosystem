# Fixna Central Authentication API (Phase B Proposal)

> **Status:** PROPOSED — pending approval at the Phase B gate
> (`API_DOCUMENTATION_AUDIT.md` §9, decisions D-Auth-Bridge, D-Canonical-Paths,
> D-Portal, D-Data). No code changed by this document.
> Evidence: audit §5 (verified against `CentralAuthController`,
> identity `AuthController`, `SecurityConfig`, per-module auth services,
> `packages/fixna-auth-client`, frontend consumers).

## 1. Canonical contract (recommended: keep implemented paths)

Verified at HEAD `983abb1`. The implemented cookie contract is already the
one `fixna-web`'s BFF and `@fixna/auth-client` use — preserve it; do **not**
rename to `/register` or add `/refresh`.

| Operation | Path | Auth | Contract (verified) |
|---|---|---|---|
| Register | `POST /api/v1/platform/auth/signup` | public | `{name,email,password,returnTo?}` → `SessionAuthResponse{success,user,redirectUrl,message}` + `Set-Cookie: FIXNA_SESSION`; `409 EMAIL_ALREADY_REGISTERED` |
| Login | `POST /api/v1/platform/auth/login` | public | `{email,password,returnTo?}` + `X-Fixna-Product` header → same + cookie; `401 INVALID_CREDENTIALS` |
| Google | `POST /api/v1/platform/auth/google` | public | `{credential (ID token),returnTo?}` verified vs Google JWKS → same + cookie |
| Current identity | `GET /api/v1/platform/auth/me` | session/Bearer | `{user, tenants[], productAccess[]}`; `401` when signed out |
| Logout (global) | `POST /api/v1/platform/auth/logout` | session/Bearer | Revokes session row **first**, then clears cookie → `204`. Server-side revocation works across products |
| Logout everywhere | `POST /api/v1/platform/auth/logout-all` | authenticated | Revokes all user sessions → `204` |
| List sessions | `GET /api/v1/platform/auth/sessions` | authenticated | Own sessions, no token material |
| Revoke session | `POST /api/v1/platform/auth/sessions/revoke` | authenticated | Own session only → `204`; `400 SESSION_ID_REQUIRED/INVALID`, `404 SESSION_NOT_FOUND` |
| **Legacy** login | `POST /api/v1/platform/auth/platform/login` | public | Bearer-shaped `AuthResponse` + `Authorization` header; **also mints cookie**. Deprecate after client audit |
| **Legacy** signup | `POST /api/v1/platform/auth/legacy/signup` | public | `201` Bearer-shaped; **also mints cookie**. Deprecate after client audit |

Session policy (verified `application.yml:100-113`): idle 30m (sliding),
absolute 24h, max 10 concurrent; opaque token, SHA-256 hash at rest; cookie
`HttpOnly; SameSite=Lax; Secure` in prod, domain `.fixna.in`.
**There is no central `/refresh`** — the session *is* the credential; renewal
is sliding activity inside the absolute timeout. Adding `/refresh` would be a
new design decision, not a rename (brief §5.1 — do not do it silently).

Filter order (verified `SecurityConfig.java:52-59`): Bearer JWT **wins**;
cookie consulted only when no Bearer auth; `CookieCsrfFilter` Origin-checks
cookie-authenticated mutations. Stateless; Spring CSRF disabled.


## 2. Tenancy / onboarding separation (brief §5.2 — do not just delete register)

Every product `register` today atomically creates module user + module tenant
+ OWNER/ADMIN membership + Bearer pair (verified: consulting
`AuthService.register`, hospitality `AuthController.register`). Target flow:

1. `POST /platform/auth/signup|google` — central identity only (exists)
2. `POST /api/v1/platform/tenants {tenantName?, productCode}` — authenticated;
   creates central tenant + OWNER membership + product entitlement atomically
   → `201` (exists)
3. Module workspace provisioned **linked to the central tenant/user** — *the
   missing bridge (§3 below)*
4. Module credential/session established per the chosen bridge composition

Invitations: `POST /platform/invitations` (ADMIN+, `201`),
`POST /platform/invitations/accept` (email-matched, `200`) — exist.
Entitlements: `POST /platform/entitlements` (ADMIN+) — exists.
Access probe: `GET /platform/products/{code}/access` (200-always access-state
model) is the correct shell probe; `GET /platform/access` has a weak
no-`tenantId` branch (`hasAccess = any membership exists`) — fix or deprecate
(D-Access-Probe).

## 3. THE decision: central↔module credential composition (D-Auth-Bridge)

Today: central identity (cookie) ⊥ module identities (Bearer). Module UUIDs
≠ central UUIDs; no linking code exists; a central login mints **no** module
token and module tokens carry no central entitlements
(`FIXNA_PRODUCT_DISCOVERY_ARCHITECTURE.md` D1/D3 explicitly deferred this
bridge as "a separate, explicitly-approved phase"). Phase C must pick **one**:

- **(i) Session-exchange** — central cookie → short-lived module-scoped token
  minted after a `CentralAccessService` check. Keeps module `TenantContext`
  machinery; adds an exchange endpoint; revocation = short TTL + exchange
  denial after central revoke.
- **(ii) Cookie-native modules** — module filters accept the central session
  and resolve tenant/role from `platform.*` + a module membership link.
  Deepest change to module auth internals; cleanest long-term.
- **(iii) Identity linking** — on central login, lazily link/create module
  user rows; module Bearer remains the operational credential. Smallest
  behavioural delta; two credentials persist longest.

**Recommendation:** (i) for LocalBoost + Consulting first (largest surfaces,
real permission systems), (iii) as the linking mechanism underneath it;
Hospitality/WA/IA follow the same pattern once their domain exists. Global
logout must kill module access under **all** options (revoke-first semantics
already implemented centrally). This needs explicit owner sign-off — it is
not guessable from code.

## 4. Per-module migration mapping (17 ops → central)

| Module | Retire (after migration) | Frontend consumers today | Replacement |
|---|---|---|---|
| localboost | `POST /auth/{register,login,refresh,logout}` | `localboost-web/src/lib/auth-api.ts:57,62,73,84` | central signup/login/google + `POST /platform/tenants` + bridge token; `globalLogout()` already wired in `sso.ts` |
| consulting (staff) | `POST /auth/{register,login,refresh,logout}` | `consulting-web/src/lib/auth-api.ts:51,56,67,76` | same; login today silently picks admin-first membership — becomes explicit tenant selection |
| hospitality | `POST /auth/{register,login,refresh}` + `GET /me` | `auth-context.tsx:82,98,127`; `api-client.ts:75` (two stacks — consolidate) | central trio + onboarding; **lowest risk** (no domain) |
| website-audit | `POST /auth/{register,login,refresh}` + `GET /me` | `website-audit-web/src/lib/api-client.ts:88` (+ login family — re-verify Phase C) | central trio + onboarding |
| invoice-assistant | `POST /auth/{register,login,refresh}` + `GET /me` | `invoice-api.ts:31,36`; `api-client.ts:88` | central trio + onboarding |

Plus the 2 central legacy twins (§1). `@fixna/auth-client`
(`packages/fixna-auth-client`) already implements login/signup/google/me/
logout/logout-all/access/products/createTenant/acceptInvitation with
`credentials:"include"` — Phase C is mostly adoption. Remaining gap (verified
in `FIXNA_PRODUCT_DISCOVERY_AUDIT.md`): product **login pages** still call
module auth; shells already consume central `me()`/access for nav.

## 5. Client portal (brief §5.3 — investigated, audit §5.6)

- Portal users **are rows in the same consulting `users` table**; `portalLogin`
  additionally requires `ClientPortalMembership(clientId,userId)`; JWT carries
  a `clientId` claim; authenticator fail-closes on revoked membership at
  login **and** refresh (refresh row stores `clientId`). Legitimate
  restricted-identity design.
- No portal register/logout; memberships granted by staff
  (`POST /clients/{id}/portal-memberships`).
- **Recommendation (D-Portal):** keep `/consulting/portal/auth/login` +
  staff-refresh-for-portal in Phase C; migrate later to central identity +
  client-scoped entitlement/role (scoped session exchange preserving
  `clientId` semantics). Open product question: full Fixna users (visible in
  `/platform/auth/me`) or intentionally invisible externals? **Do not remove
  until answered.**

## 6. Account continuity (D-Data) — gate before any data work

Seed `fixnainfo@gmail.com` rows per schema use a 61-char placeholder BCrypt
(not a valid 60-char hash) → seeded module rows cannot password-login today.
Real per-schema user counts and email overlap with `platform.users` are
unknown from code alone. **Phase B gate: query each schema's `users` table
before choosing lazy-link vs one-time migration.** No database change is
proposed until then; existing valid accounts must keep working under every
option in §3.
