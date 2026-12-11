# Fixna API Deprecation & Migration Plan (Phase B Proposal)

> **Status:** PROPOSED — pending Phase B gate (audit §9 decisions
> D-Auth-Bridge, D-Canonical-Paths, D-Portal, D-Data, D-Health-Dups,
> D-Access-Probe, D-IA-Download). **No endpoint is removed by this document.**
> Rule (brief §17/§18): migrate consumers first, deprecate second, remove
> last — with tests green at every step. No auto-deploy, ever.

## 1. Migration waves

| Wave | Scope (ops) | Consumers to move first | Deprecation signal | Removal gate |
|---|---|---|---|---|
| **W1** Central legacy twins (2) | `POST /platform/auth/platform/login`, `POST /platform/auth/legacy/signup` | `fixna-web` BFF already targets central cookie endpoints; audit any Bearer-shaped client | `deprecated: true` in regenerated OpenAPI + `Sunset` header candidate | Zero callers in logs/frontend search for ≥ 1 release |
| **W2** Per-module auth (17) | localboost ×4, consulting ×4, hospitality ×3 (+`GET /me`), website-audit ×3 (+`GET /me`), invoice-assistant ×3 (+`GET /me`) | Login pages only — shells already use central `me()`/access via `sso.ts` + `@fixna/auth-client`. Files: `localboost-web/src/lib/auth-api.ts`, `consulting-web/src/lib/auth-api.ts`, `hospitality-web/src/lib/auth-context.tsx` (+ unused `api-client.ts`), `website-audit-web/src/lib/api-client.ts`, `invoice-assistant-web/src/lib/invoice-api.ts` | Same as W1; register split per `FIXNA_CENTRAL_AUTHENTICATION_API.md` §2 (signup → `POST /platform/tenants` → module provisioning via chosen bridge) | Bridge (D-Auth-Bridge) live + per-module login/register/refresh tests replaced by central-flow tests; existing accounts verified (§6 D-Data) |
| **W3** Health duplicates (4) | `/localboost/health{,/ready}`, `/consulting/health{,/ready}` | Probe consumers (Dokploy/Traefik/uptime checks) — confirm they use shared `/api/v1/health{,/ready}`; note dups are currently **not** `permitAll` (audit §6) | Document canonical probe; add `permitAll` to dups *or* remove after probe check (owner call) | Probe-consumer confirmation recorded |
| **W4** Weak access probe (1) | `GET /platform/access` no-`tenantId` branch | `@fixna/auth-client.access()` + product shells → standardise on `GET /platform/products/{code}/access` | Deprecate branch (keep endpoint with `tenantId` required) or fix semantics | Shells migrated; `access()` helper updated |
| **W5** Portal auth (1 + refresh path) | `POST /consulting/portal/auth/login` (+ staff `/auth/refresh` for portal rows) | `consulting-web/src/lib/portal-api.ts` (separate client + `fixna.portal.refreshToken`) | **None until D-Portal answered** — separate identity model, documented in audit §5.6 | Portal user lifecycle migrated to central identity + client-scoped entitlement; `clientId`-claim semantics preserved |

Deliberately **not** in any wave: `POST /platform/auth/signup` (canonical —
the attached spec's legacy contract for this path is simply regenerated
correctly in Phase D), all 171 unique business operations, the Razorpay
webhook (signature auth is correct as-is).

## 2. Compatibility rules

- Temporary compat endpoints, if needed during W2, are marked
  `deprecated: true` with a removal date in the OpenAPI description — never
  silently documented as active.
- No route re-prefixing (audit §6: no ownership defects). The double-
  `platform` legacy login path disappears with W1, not by rename.
- OperationId changes (Phase D) require regenerating any spec-generated
  clients; treat clients generated from the attached stale spec as already
  broken for `/platform/auth/signup` (audit §5.3) and regenerate.
- Behavioural fixes that ride along (Phase E, each with tests): WA/IA
  `hasPermission` stubs, IA `list()` pagination, `/files/download` endpoint
  or stop emitting URLs, Razorpay property-prefix collapse, module-health
  `permitAll` question (W3).

## 3. Rollback

Backend deprecations are additive until removal (old routes keep working
under `deprecated: true`); rollback = revert the removing commit. Frontend
migrations revert per-app (`auth-api.ts` restoration). No destructive DB
migrations are part of this programme; D-Data (account linking) is lazy-link
or additive until explicitly approved. Product-discovery kill switches
(`NEXT_PUBLIC_PRODUCT_DISCOVERY_ENABLED`) remain the per-app safety valve.

## 4. Verification per wave

`npm run test:platform-api` + per-app builds (matrix in
`.agents/skills/fixna-ecosystem-map/references/service-matrix.md`) +
targeted auth tests (central registration/login/Google/session/logout/
revocation; product API via central session; cross-tenant denial; revoked
membership denial; webhook signature). Baseline smoke at HEAD `983abb1`:
17 tests (SecurityConfig ×3 suites, CentralLogout, TenantContext ×2 suites)
green — full-suite baseline is a Phase C entry gate.
