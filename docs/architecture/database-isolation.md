# Database isolation

Since the 2026-12-10 consolidation, all products share **one PostgreSQL
database** (`platform_db`) but stay isolated by **schema**: one schema and one
Flyway history per module. Migration files must never be merged or shared
between schema directories.

## Topology

| Module | Schema | Migrations |
|--------|--------|------------|
| Shared identity/contact/billing | `platform` | `backend/platform-api/src/main/resources/db/migration/platform/` |
| LocalBoost | `localboost` | `backend/platform-api/src/main/resources/db/migration/localboost/` |
| Consulting | `consulting` | `backend/platform-api/src/main/resources/db/migration/consulting/` |
| Hospitality | `hospitality` | `backend/platform-api/src/main/resources/db/migration/hospitality/` |
| Website Audit | `websiteaudit` | `backend/platform-api/src/main/resources/db/migration/websiteaudit/` |
| Invoice Assistant | `invoiceassistant` | `backend/platform-api/src/main/resources/db/migration/invoiceassistant/` |

Each environment has its own PostgreSQL instance/database. Locally,
`docker compose up -d` provides `platform_db` on `localhost:5432` (plus Redis
and Mailhog).

## Connection defaults

```bash
# Runtime (DML only)
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/platform_db
DATABASE_USERNAME=platform_user
DATABASE_PASSWORD=your-runtime-password

# Flyway (DDL owner)
SPRING_FLYWAY_USER=fixna_user
SPRING_FLYWAY_PASSWORD=your-admin-password
```

Flyway runs automatically on platform-api startup — one instance per schema
(`FlywaySchemaStrategy`), each with its own `flyway_schema_history` table.
Provision roles/schemas before the first boot with
`tools/platform/sql/create-platform-database.sql`; see
[`docs/database/README.md`](../database/README.md).

## Rules

1. **Never merge** migration files across schema directories — version numbers
   are only unique within their schema's history.
2. **Every entity declares its module schema** (`@Table(schema = …)`); the
   only unqualified entities are the shared billing tables from
   `fixna-platform-common`, resolved to `platform` via
   `hibernate.default_schema=platform` (guarded by
   `EntitySchemaQualificationTest`).
3. **Runtime never connects as the DDL owner** — `platform_user` (DML) for the
   app, `fixna_user` for Flyway.
4. Production `platform_db` is provisioned once per environment (Dokploy
   managed PostgreSQL or Render Postgres via `render-platform-api.yaml`).

## Migration index

| Module (schema) | Versions | Docs |
|---------|----------|------|
| platform | V1–V4 | [`docs/database/README.md`](../database/README.md) |
| localboost | V1–V12 | [`docs/database/README.md`](../database/README.md), [`docs/products/localboost/`](../products/localboost/) |
| consulting | V1–V20 | [`docs/implementation/`](../implementation/) phase docs |
| hospitality | V1–V5 | [`docs/database/README.md`](../database/README.md) |
| websiteaudit | V1–V6 | [`docs/specs/website-audit-database-design.md`](../specs/website-audit-database-design.md) |
| invoiceassistant | V1–V11 | [`docs/specs/invoice-assistant-database-design.md`](../specs/invoice-assistant-database-design.md) |

See [ADR-008](../decisions/ADR-008-database-isolation.md) (historical: written
for the pre-consolidation per-product-database topology).
