# Fixna Ecosystem — Agent & development guide

This monorepo hosts **multiple products** behind **one consolidated backend**.
Since 2026-12-10 the five standalone APIs (`localboost-api`, `consulting-api`,
`website-audit-api`, `invoice-assistant-api`, `hospitality-api`) were merged
into a single modular monolith, `backend/platform-api`, and removed. Products
remain isolated as **modules + PostgreSQL schemas** inside one `platform_db`;
each web app still deploys independently.

## Products (modules of `platform-api`)

| Product | Module (`in.fixna.platform.*`) | Schema | Web | Agent rules | Requirements |
|---------|-------------------------------|--------|-----|-------------|--------------|
| **LocalBoost** | `localboost` | `localboost` | `frontend/localboost-web` | `.cursor/products/localboost/` | `docs/products/localboost/requirements/` |
| **Consulting** | `consulting` | `consulting` | `frontend/consulting-web` | `.cursor/products/consulting/` | `docs/implementation/` |
| **Website Audit** | `websiteaudit` | `websiteaudit` | `frontend/website-audit-web` | `.cursor/products/website-audit/` | `docs/specs/website-audit-*.md` |
| **Invoice Assistant** | `invoiceassistant` | `invoiceassistant` | `frontend/invoice-assistant-web` | `.cursor/products/invoice-assistant/` | `docs/specs/invoice-assistant-*.md` |
| **Hospitality** | `hospitality` | `hospitality` | `frontend/hospitality-web` | `.cursor/products/hospitality/` | `docs/specs/` |
| **Fixna Corporate Site** | `identity` + `contact` (shared) | `platform` | `frontend/fixna-web` | — | `docs/implementation-status.md` |

Shared libraries:
- Java: `backend/libs/fixna-platform-common` (install to `~/.m2` via `npm run bootstrap:maven` before building `platform-api`)
- Web packages: `packages/fixna-brand` (`@fixna/brand`), `packages/fixna-design-system` (`@fixna/design-system`)

Backend entry point: `backend/platform-api` (`PlatformApplication`, port 80 in
containers, health `GET /api/v1/health/ready`). Module APIs are prefixed:
`/api/v1/{localboost|consulting|hospitality|website-audit|invoice-assistant}/**`;
shared surface: `/api/v1/health/**`, `/api/v1/contact`, `/api/v1/platform/auth/**`.
See [`PLATFORM_API_ARCHITECTURE.md`](PLATFORM_API_ARCHITECTURE.md) and
[`API_COMPATIBILITY_REPORT.md`](API_COMPATIBILITY_REPORT.md).

## Before every change

1. Read this file.
2. Read the product-specific rules under `.cursor/products/{product}/rules/` when present (currently `localboost` and `consulting` only; for other products check `docs/specs/` and `docs/products/`, and load `.agents/skills/fixna-ecosystem-map/SKILL.md` for the full service/quirk map).
3. Read relevant requirements and architecture docs for that product only.
4. Inspect existing code before creating or replacing files.
5. Check database migrations and API contracts for **that product's module**.
6. Implement only the requested scope — do not merge domains across modules.
7. Add or update tests.
8. Update documentation when behavior or contracts change.

## Non-negotiable (all products)

- Preserve multi-tenant isolation.
- Never trust a tenant ID supplied by the client.
- Never expose secrets or tokens in logs.
- Every schema change requires a **new Flyway migration** in that module's
  schema directory only (`backend/platform-api/src/main/resources/db/migration/{module}/`).
- AI output is untrusted — validate before use; no autonomous spending or external actions.
- Controllers contain no business logic.
- Do not introduce dependencies without a documented reason.
- Do not rewrite unrelated code.
- **Never merge Flyway migrations** across module directories — each schema
  keeps its own `flyway_schema_history` and version sequence.

## Database scripts

One database (`platform_db`), one schema per module, per-schema Flyway histories:

| Module (schema) | Migrations | Versions |
|---------|------------|----------|
| `platform` (shared identity/contact/billing) | `backend/platform-api/src/main/resources/db/migration/platform/` | V1–V4 |
| `localboost` | `backend/platform-api/src/main/resources/db/migration/localboost/` | V1–V12 |
| `consulting` | `backend/platform-api/src/main/resources/db/migration/consulting/` | V1–V20 |
| `hospitality` | `backend/platform-api/src/main/resources/db/migration/hospitality/` | V1–V5 |
| `websiteaudit` | `backend/platform-api/src/main/resources/db/migration/websiteaudit/` | V1–V6 |
| `invoiceassistant` | `backend/platform-api/src/main/resources/db/migration/invoiceassistant/` | V1–V11 |

Index: [`docs/database/README.md`](docs/database/README.md). Provisioning/repair:
`tools/platform/sql/create-platform-database.sql`, `repair-platform-grants.sql`,
`validate-platform-database.sql`.

## Local development

```bash
docker compose up -d                    # platform_db (5432) + Redis (6379) + Mailhog (1025/8025); API published on 127.0.0.1:8080
npm run bootstrap:maven                 # Required once (or after platform-common changes) before Maven runs
npm run test:platform-api               # Consolidated backend tests
npm run build:all                       # localboost-web + consulting-web only (see .github/workflows/ci.yml for all 6 webs)
```

Per product — see [`docs/scaffolding.md`](docs/scaffolding.md) and `backend/platform-api/README.md`.

## LocalBoost legacy content

Migrated from standalone `fixna-localboost` repo (retiring):

- Product docs: `docs/products/localboost/`
- AI prompts/schemas: `ai/localboost/`
- Cursor workflows: `.cursor/products/localboost/workflows/`
- Original agent guide: `docs/products/localboost/AGENTS.md`

## Completion report

At the end of a task report:

- files changed
- behavior implemented
- tests added/run
- migrations added (if any)
- assumptions
- known limitations
- next recommended task
