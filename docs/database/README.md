# Database scripts — Fixna Ecosystem

Since the 2026-12-10 consolidation there is **one PostgreSQL database**
(`platform_db`) with **one schema per product module** and **one Flyway
history per schema**. Never merge migrations across schema directories.

## Database topology

| Schema | Module | Migrations | Versions |
|--------|--------|------------|----------|
| `platform` | Shared identity, contact, billing tables | [`backend/platform-api/src/main/resources/db/migration/platform/`](../../backend/platform-api/src/main/resources/db/migration/platform/) | V1–V6 |
| `localboost` | LocalBoost | [`backend/platform-api/src/main/resources/db/migration/localboost/`](../../backend/platform-api/src/main/resources/db/migration/localboost/) | V1–V13 |
| `consulting` | Consulting | [`backend/platform-api/src/main/resources/db/migration/consulting/`](../../backend/platform-api/src/main/resources/db/migration/consulting/) | V1–V22 |
| `hospitality` | Hospitality | [`backend/platform-api/src/main/resources/db/migration/hospitality/`](../../backend/platform-api/src/main/resources/db/migration/hospitality/) | V1–V6 |
| `websiteaudit` | Website Audit | [`backend/platform-api/src/main/resources/db/migration/websiteaudit/`](../../backend/platform-api/src/main/resources/db/migration/websiteaudit/) | V1–V7 |
| `invoiceassistant` | Invoice Assistant | [`backend/platform-api/src/main/resources/db/migration/invoiceassistant/`](../../backend/platform-api/src/main/resources/db/migration/invoiceassistant/) | V1–V12 |

Local seed: `backend/platform-api/src/main/resources/db/seed/local-test-data.sql`.

## Roles and access

| Role | Purpose |
|------|---------|
| `fixna_user` | DDL owner — Flyway migrates as this role (`SPRING_FLYWAY_USER`/`SPRING_FLYWAY_PASSWORD`). Owns all schemas/objects. |
| `platform_user` | Runtime DML-only role — the app connects as this user (`DATABASE_USERNAME`/`DATABASE_PASSWORD`). |

Provision once, **before the first boot**, with
[`tools/platform/sql/create-platform-database.sql`](../../tools/platform/sql/create-platform-database.sql).
Per-schema grant migrations (platform V4, localboost V12, consulting V20,
hospitality V5, websiteaudit V6, invoiceassistant V11) re-assert
`platform_user` DML grants on every boot and self-repair the SQLState 42501
(`permission denied for table ...`) failure mode — see
`backend/platform-api/README.md`. Immediate repair without redeploy:

```bash
psql -U fixna_user -d platform_db -v ON_ERROR_STOP=1 -f tools/platform/sql/repair-platform-grants.sql
# Verify (expect 0 rows under "Privileges spot-check: ALL product schemas"):
psql -U fixna_user -d platform_db -f tools/platform/sql/validate-platform-database.sql
```

### Multi-tenant isolation rules

- Each module's data lives only in its own schema; entities declare `schema=`.
- Tenant scope always comes from the authenticated context — never client input.
- Cross-module repository access is prohibited; communicate via services/events.
- Never use the `postgres` superuser in application connection strings.

## Quick reference

See the topology table above — all migrations live under
`backend/platform-api/src/main/resources/db/migration/{schema}/`.

## How migrations run

Flyway runs **automatically on platform-api startup**, one instance per schema
(`FlywaySchemaStrategy`), each with its own `flyway_schema_history` table —
version numbers are scoped to their schema directory and never collide.

```bash
# Local (docker compose provides platform_db on localhost:5432)
docker compose up -d
npm run bootstrap:maven
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local
# or: docker compose up -d platform-api   # published on 127.0.0.1:8080
```

Local connection defaults (`application-local.yml`): database `platform_db`
on `localhost:5432`, runtime user `platform_user`, Flyway user `fixna_user`.
Set the passwords via env (`DATABASE_PASSWORD`, `SPRING_FLYWAY_PASSWORD`) —
see [`.env.example`](../../.env.example).

## Product documentation

- Consulting schema phases: [`docs/implementation/`](../implementation/)
- LocalBoost schema docs: [`docs/products/localboost/04-database/`](../products/localboost/04-database/)
- LocalBoost requirements: [`docs/products/localboost/requirements/`](../products/localboost/requirements/)
- Website Audit specs: [`docs/specs/website-audit-database-design.md`](../specs/website-audit-database-design.md)
- Invoice Assistant specs: [`docs/specs/invoice-assistant-database-design.md`](../specs/invoice-assistant-database-design.md)
- Consolidation record: [`DATABASE_CONSOLIDATION_PLAN.md`](../../DATABASE_CONSOLIDATION_PLAN.md)

## Local seed

The consolidated `local` profile seeds demo data from
`backend/platform-api/src/main/resources/db/seed/local-test-data.sql`
(wired via the module `LocalTestDataSeeder`s). The per-service demo SQL
under `tools/*/sql/` was removed with the standalone APIs.

## Fully-central auth re-key (hospitality V6, websiteaudit V7, invoiceassistant V12, localboost V13, consulting V21–V22)

Hospitality product-level auth was deleted under fully-central auth
(`CENTRAL_AUTH_PROGRESS.md` Chunk 2): login happens only centrally
(`/api/v1/platform/auth/**`, `FIXNA_SESSION` cookie) and module contexts
carry CENTRAL tenant/user ids. Hospitality **V6** (`V6__central_auth_rekey.sql`)
re-keys `hospitality.subscriptions.tenant_id` from module tenant → central
tenant (module membership → module user email → central user → ACTIVE central
membership). The module identity tables are archived as
`users_legacy_module_auth` / `tenants_legacy_module_auth` /
`tenant_memberships_legacy_module_auth` (never dropped silently);
`refresh_tokens` is dropped as dead credentials. Unmappable subscription rows
keep their module tenant id and are listed by the validation queries in the
migration header. The same pattern applies to later chunks (localboost V13,
consulting V21).

> **Incident note (2026-12-11):** hospitality V6 originally added a
> `ck_subscriptions_tenant_known` CHECK constraint with subqueries
> (`tenant_id IN (SELECT id FROM ...)`), which PostgreSQL rejects —
> `ERROR: cannot use subquery in check constraint` — and the whole
> platform-api boot failed at the hospitality schema (websiteaudit and
> invoiceassistant never ran). The constraint was removed (no replacement:
> integrity is app-level, ids come from `CentralProductContextFilter`).
> The same fix round also (a) moved websiteaudit V7 / invoiceassistant V12
> FK drops **before** their re-key UPDATEs (central ids are absent from the
> module tables, so UPDATE-then-drop fails with FK violations on populated
> databases) and (b) unscrambled invoiceassistant V12 (truncated
> `tenant_quotas` UPDATE, orphaned statement tail, displaced COMMENT).
> All three files had **never applied successfully anywhere**, so editing
> them was checksum-safe; `localboost V13` / `consulting V21`–`V22`
> (applied in prod) were left untouched.

Website Audit **V7** (`V7__central_auth_rekey.sql`, Chunk 3) re-keys
`website_audits` (+`created_by_user_id`), `website_audit_checks`,
`website_audit_jobs` (+`created_by_user_id`), `website_audit_pages` and
`ai_usage_logs` (+`user_id`) module→central the same way; identity tables are
archived `*_legacy_module_auth` and `refresh_tokens` is dropped. Unmappable
rows keep their module ids and are listed by the validation queries in the
migration header.

LocalBoost **V13** (`V13__central_auth_rekey.sql`, Chunk 5) re-keys
`businesses`, `business_locations`, `campaigns`, `campaign_offers`,
`audiences`, `geo_targets`, `creatives`, `campaign_channels`,
`platform_connections`, `campaign_metrics`, `leads`, `ai_recommendations`,
`ai_usage`, `ai_usage_log` (+`user_id`), `subscriptions` and `audit_logs`
(+`user_id`) module→central the same way; identity tables are archived
`*_legacy_module_auth` and `refresh_tokens` is dropped. Unmappable rows keep
their module ids and are listed by the validation queries in the migration
header.

Consulting **V21** (`V21__central_auth_rekey.sql`, Chunk 6) deletes the
consulting **staff** product-level auth stack (`AuthController`/`AuthService`/
`ConsultingTenantTokenAuthenticator`/session-exchange; staff login is central
only via `/api/v1/platform/auth/**` + `FIXNA_SESSION`) and re-keys every
consulting table carrying tenant/user refs module→central the same way:
`clients`, `client_contacts`, `client_portal_memberships` (+`user_id`),
`consulting_profiles`, `consulting_services`, `engagements`, `projects`,
`milestones`, `tasks`, `meetings` (+`organizer_user_id`), `proposals`,
`proposal_items`, `invoices`, `invoice_lines`, `payments`
(+`recorded_by_user_id`), `testimonials`, `ai_usage_logs` (+`user_id`),
`tenant_quotas`, `subscriptions`, `audit_logs` (+`user_id`) and
`notifications` (+`user_id`). Module identity tables are archived
`*_legacy_module_auth`; `refresh_tokens` is **kept and re-keyed** (not dropped)
because the client-portal token flow (`PortalAuthService`, `clientId`-scoped
JWTs) deliberately survives Chunk 6 and is retired in Chunk 7 — unmappable
rows keep their module ids and are listed by the validation queries in the
migration header.

Consulting **V22** (`V22__drop_portal_refresh_tokens.sql`, Chunk 7) retires the
client-portal token flow entirely: the portal is fully central (central
`FIXNA_SESSION` cookie; `CentralProductContextFilter` resolves the
`ClientPortalMembership` scope per request from the `X-Fixna-Client-Id`
hint, fail-closed) and the consulting `JwtService`/`RefreshToken` stack is
deleted, so `consulting.refresh_tokens` is **dropped** as documented dead
credentials (hashed bearer rows are not retained). The V21-archived
`*_legacy_module_auth` tables are untouched; no cross-schema FKs are created.

Invoice Assistant **V12** (`V12__central_auth_rekey.sql`, Chunk 4) re-keys
`invoice_records` (+`created_by_user_id`), `invoice_record_lines`,
`invoice_documents` (+`uploaded_by_user_id`), `invoice_document_extractions`
(+`approved_by_user_id`), `invoice_document_fields` (+`confirmed_by_user_id`),
`invoice_document_jobs`, `tenant_quotas`, `subscriptions` and `audit_logs`
(+`user_id`) module→central the same way; identity tables are archived
`*_legacy_module_auth` and `refresh_tokens` is dropped. Unmappable rows keep
their module ids and are listed by the validation queries in the migration
header.
