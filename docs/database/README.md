# Database scripts — Fixna Ecosystem

Since the 2026-12-10 consolidation there is **one PostgreSQL database**
(`platform_db`) with **one schema per product module** and **one Flyway
history per schema**. Never merge migrations across schema directories.

## Database topology

| Schema | Module | Migrations | Versions |
|--------|--------|------------|----------|
| `platform` | Shared identity, contact, billing tables | [`backend/platform-api/src/main/resources/db/migration/platform/`](../../backend/platform-api/src/main/resources/db/migration/platform/) | V1–V4 |
| `localboost` | LocalBoost | [`backend/platform-api/src/main/resources/db/migration/localboost/`](../../backend/platform-api/src/main/resources/db/migration/localboost/) | V1–V12 |
| `consulting` | Consulting | [`backend/platform-api/src/main/resources/db/migration/consulting/`](../../backend/platform-api/src/main/resources/db/migration/consulting/) | V1–V20 |
| `hospitality` | Hospitality | [`backend/platform-api/src/main/resources/db/migration/hospitality/`](../../backend/platform-api/src/main/resources/db/migration/hospitality/) | V1–V5 |
| `websiteaudit` | Website Audit | [`backend/platform-api/src/main/resources/db/migration/websiteaudit/`](../../backend/platform-api/src/main/resources/db/migration/websiteaudit/) | V1–V6 |
| `invoiceassistant` | Invoice Assistant | [`backend/platform-api/src/main/resources/db/migration/invoiceassistant/`](../../backend/platform-api/src/main/resources/db/migration/invoiceassistant/) | V1–V11 |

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
