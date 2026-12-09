# Fixna Ecosystem — Agent & development guide

This monorepo hosts **multiple independent products**. Each product deploys separately (API + web + database).

## Products

| Product | API | Web | Agent rules | Requirements |
|---------|-----|-----|-------------|--------------|
| **LocalBoost** | `backend/localboost-api` | `frontend/localboost-web` | `.cursor/products/localboost/` | `docs/products/localboost/requirements/` |
| **Consulting** | `backend/consulting-api` | `frontend/consulting-web` | `.cursor/products/consulting/` | `docs/implementation/` |
| **Website Audit** | `backend/website-audit-api` | `frontend/website-audit-web` | `.cursor/products/website-audit/` | `docs/specs/website-audit-*.md` |
| **Invoice Assistant** | `backend/invoice-assistant-api` | `frontend/invoice-assistant-web` | `.cursor/products/invoice-assistant/` | `docs/specs/invoice-assistant-*.md` |
| **Hospitality** | `backend/hospitality-api` | `frontend/hospitality-web` | `.cursor/products/hospitality/` | `docs/specs/` |
| **Fixna Corporate Site** | — | `frontend/fixna-web` | — | `docs/implementation-status.md` |

Shared libraries:
- Java: `backend/libs/fixna-platform-common` (install to `~/.m2` via `npm run bootstrap:maven` before building any API)
- Web packages: `packages/fixna-brand` (`@fixna/brand`), `packages/fixna-design-system` (`@fixna/design-system`)

## Before every change

1. Read this file.
2. Read the product-specific rules under `.cursor/products/{product}/rules/` when present (currently `localboost` and `consulting` only; for other products check `docs/specs/` and `docs/products/`, and load `.agents/skills/fixna-ecosystem-map/SKILL.md` for the full service/quirk map).
3. Read relevant requirements and architecture docs for that product only.
4. Inspect existing code before creating or replacing files.
5. Check database migrations and API contracts for **that product**.
6. Implement only the requested scope — do not merge domains across products.
7. Add or update tests.
8. Update documentation when behavior or contracts change.

## Non-negotiable (all products)

- Preserve multi-tenant isolation.
- Never trust a tenant ID supplied by the client.
- Never expose secrets or tokens in logs.
- Every schema change requires a **new Flyway migration** in that product's service only.
- AI output is untrusted — validate before use; no autonomous spending or external actions.
- Controllers contain no business logic.
- Do not introduce dependencies without a documented reason.
- Do not rewrite unrelated code.
- **Never merge Flyway migrations** between `consulting-api`, `localboost-api`, or future services.

## Database scripts

| Product | Migrations | Docs |
|---------|------------|------|
| Consulting | `backend/consulting-api/src/main/resources/db/migration/` | `backend/consulting-api/src/main/resources/db/README.md` |
| LocalBoost | `backend/localboost-api/src/main/resources/db/migration/` | `backend/localboost-api/src/main/resources/db/README.md` |
| Website Audit | `backend/website-audit-api/src/main/resources/db/migration/` | `backend/website-audit-api/src/main/resources/db/README.md` |
| Invoice Assistant | `backend/invoice-assistant-api/src/main/resources/db/migration/` | `backend/invoice-assistant-api/src/main/resources/db/README.md` |
| Hospitality | `backend/hospitality-api/src/main/resources/db/migration/` | `backend/hospitality-api/src/main/resources/db/README.md` |

Index: [`docs/database/README.md`](docs/database/README.md)

## Local development

```bash
docker compose up -d                    # Redis (6379) + Mailhog (1025/8025); APIs connect to PostgreSQL directly
npm run bootstrap:maven                 # Required once (or after platform-common changes) before per-API Maven runs
npm run test:all-apis                   # Runs localboost-api + consulting-api only (see .github/workflows/ci.yml for all 5 APIs)
npm run build:all                       # Runs localboost-web + consulting-web only (see .github/workflows/ci.yml for all 6 webs)
```

Per product — see [`docs/scaffolding.md`](docs/scaffolding.md) and service READMEs.

## LocalBoost legacy content

Migrated from standalone `fixna-localboost` repo (retiring):

- Product docs: `docs/products/localboost/`
- AI prompts/schemas: `ai/localboost/`
- Cursor workflows: `.cursor/products/localboost/workflows/`
- Demo SQL: `tools/localboost/sql/`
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
