# Fixna Platform API — Product Grouping (Phase B Proposal)

> **Status:** PROPOSED — pending approval at the Phase B gate
> (`API_DOCUMENTATION_AUDIT.md` §9). No code changed by this document.
> **Source of truth for "today":** `API_DOCUMENTATION_AUDIT.md` §8
> (independent re-extraction, 203 operations / 50 controllers, HEAD `983abb1`).

## 1. Ownership model (verified, audit §6)

One backend (`backend/platform-api`), one PostgreSQL database (`platform_db`),
one schema + Flyway history per product. Ownership never crosses modules;
Swagger tags express ownership, they do not create it.

| Prefix | Module | Schema | Web app | Grouping verdict |
|---|---|---|---|---|
| `/api/v1/platform/**` | `identity` | `platform` | `fixna-web` (+ all shells via SSO) | Shared platform capability — correctly **not** product-prefixed |
| `/api/v1/contact` | `contact` | `platform` | `fixna-web` | Shared public surface |
| `/api/v1/health/**` | `common` | — | probes | System operations |
| `/api/v1/localboost/**` | `localboost` | `localboost` | `localboost-web` | Keep |
| `/api/v1/consulting/**` | `consulting` | `consulting` | `consulting-web` | Keep |
| `/api/v1/website-audit/**` | `websiteaudit` | `websiteaudit` | `website-audit-web` | Keep — **real product** (omitted from the brief's §4 list; evidence in audit §6) |
| `/api/v1/invoice-assistant/**` | `invoiceassistant` | `invoiceassistant` | `invoice-assistant-web` | Keep — **real product** (same note) |
| `/api/v1/hospitality/**` | `hospitality` | `hospitality` | `hospitality-web` | Keep — **auth + `/me` only; no domain endpoints exist** |

No route requires re-prefixing on ownership grounds. Consulting-web embedding
website-audit / invoice-intake *views* is cross-module HTTP consumption, not
ownership (verify in Phase B that no table-sharing exists).

## 2. Tag taxonomy (proposed)

Convention: `{Product} - {Capability}`. Tags are an OpenAPI presentation
device; paths stay as implemented (tag ≠ path, e.g. the Razorpay webhook).

### Platform (shared)

- `Platform - Authentication` — canonical central auth (8 ops) + legacy twins
  (2 ops, deprecated in Phase D; removed only after Phase C migration)
- `Platform - Tenants` — `POST /platform/tenants` (central onboarding)
- `Platform - Memberships` — *no dedicated endpoints today* (memberships are
  created via tenants/invitations); declared only when endpoints exist
- `Platform - Invitations` — create + accept (2 ops)
- `Platform - Entitlements` — grant/update (1 op)
- `Platform - Product Access` — `GET /platform/access` probe (fix/deprecate
  per D-Access-Probe), `GET /platform/products/{code}/access`, access requests (2 ops)
- `Platform - Products` — public registry list/detail (2 ops)
- `Platform - Sessions` — list/revoke own sessions (2 ops; may fold into
  Authentication — Phase D choice, one owner)
- `Platform - Contact` — `POST /contact` (1 op, public)
- `Platform - Platform Administration` — *no endpoints today*; do not declare

> Brief §4A lists `Platform - Users` and `Platform - Platform Administration`.
> Neither has endpoints in code; per grouping rule 4 they are **not declared**
> until implemented. `Platform - Memberships` likewise deferred.


### LocalBoost (61 ops today, incl. 4 legacy auth + 2 health dups that retire)

`LocalBoost - Businesses` · `LocalBoost - Campaigns` (incl. launch) ·
`LocalBoost - Campaign Offers` *(no endpoints — do not declare)* ·
`LocalBoost - Audiences` · `LocalBoost - Geo Targeting` ·
`LocalBoost - Creatives` · `LocalBoost - Leads` · `LocalBoost - Analytics` ·
`LocalBoost - Advertising Connections` · `LocalBoost - Subscriptions` ·
`LocalBoost - Audit` · `LocalBoost - AI Assistance` *(today's `ai` tag)*
· `LocalBoost - Tenants` (module tenant/membership, 4 ops) ·
`LocalBoost - Platform Administration` (`/admin/**`, INTERNAL-gated)

### Consulting (83 ops today, incl. 4 legacy auth + 1 portal auth + 2 health dups)

`Consulting - Profile` · `Consulting - Services` · `Consulting - Clients`
(+ `Client Contacts` folded in — same controller today) ·
`Consulting - Client Portal` (portal reads, 9 ops) ·
`Consulting - Testimonials` · `Consulting - Proposals` ·
`Consulting - Projects` (incl. tasks/milestones — same controller) ·
`Consulting - Engagements` · `Consulting - Meetings` ·
`Consulting - Invoices` · `Consulting - Invoice Documents` ·
`Consulting - AI Assistance` · `Consulting - Website Audits` *(consulting-web
views call the standalone Website Audit product — tag stays with that product;
no consulting-owned audit endpoints exist)*

### Website Audit (13 ops) / Invoice Assistant (19 ops) / Hospitality (4 ops)

`Website Audit - Authentication (legacy → retire)` · `Website Audit - Audits` ·
`Website Audit - Users` (`GET /me`) ·
`Invoice Assistant - Authentication (legacy → retire)` ·
`Invoice Assistant - Invoice Documents` (+ jobs) · `Invoice Assistant - Users` —
`Hospitality - Authentication (legacy → retire)` · `Hospitality - Users`.
Hospitality declares **no domain groups** until domain endpoints exist.

### Shared / System

- `Integrations - Razorpay Webhooks` — 1 op; path stays
  `/localboost/billing/webhooks/razorpay`
- `System - Health` / `System - Readiness` — shared `/api/v1/health{,/ready}`;
  module duplicates (`/localboost/health`, `/consulting/health`) deprecated
  after the probe-consumer check (and note: they are currently **not**
  `permitAll`, audit §6 correction)

## 3. OpenAPI mechanics (Phase D implementation, specified now)

1. Single `OpenAPI` bean (today: LocalBoost-titled `OpenApiConfig`) is
   corrected: title `Fixna Platform API`, description naming all products +
   auth model, explicit `servers` per profile (local `http://localhost:8080`;
   prod HTTPS public host via env — never a hardcoded internal host).
2. `securitySchemes`: `sessionCookie` (`FIXNA_SESSION`, `apiKey` in cookie),
   `bearerAuth` (JWT `Authorization: Bearer`), `razorpaySignature`
   (`X-Razorpay-Signature` header, webhook op only). Global `security` =
   cookie-or-bearer; public ops override with `security: []`.
3. Every `@Tag` renamed to the taxonomy above (kills duplicate `campaigns`/
   `ai` declarations); every untagged controller (9 today) gets a tag;
   every handler gets an explicit unique `operationId`
   (`{verb}{Product}{Resource}`, e.g. `getConsultingProposal`).
4. Tag metadata declared once in config (name + description + ownership);
   validator (Phase D) fails on duplicate tags, missing tags,
   missing summaries, duplicate operationIds, unresolved `$ref`s.
5. Springdoc stays **disabled in prod** (`application-prod.yml:59-63`); the
   attached JSON came from a non-prod render — keep that posture.

## 4. Decisions needed

- **D-Product-Tags** (audit §9.3): approve including Website Audit +
  Invoice Assistant groups and `Platform - Contact` / `Integrations - …`.
- Confirm `Platform - Sessions` as its own group vs folded into Authentication.
