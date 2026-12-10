# Build and Deployment Model

## One backend, independent frontend builds

Since the 2026-12-10 consolidation the backend is a single deployable
(`backend/platform-api`, modular monolith). Web apps still build and deploy
independently; each targets its module prefix on the shared API host.

| Product | Frontend | Suggested deployment | API module | Database schema |
|---|---|---|---|---|
| LocalBoost | frontend/localboost-web | app.fixna.in | `localboost` (`/api/v1/localboost`) | `localboost` |
| Consulting | frontend/consulting-web | consulting.fixna.in | `consulting` (`/api/v1/consulting`) | `consulting` |
| Website Audit | frontend/website-audit-web | websiteaudit.fixna.in | `websiteaudit` (`/api/v1/website-audit`) | `websiteaudit` |
| Invoice Assistant | frontend/invoice-assistant-web | invoice.fixna.in | `invoiceassistant` (`/api/v1/invoice-assistant`) | `invoiceassistant` |
| Hospitality | frontend/hospitality-web | hospitality.fixna.in | `hospitality` (`/api/v1/hospitality`) | `hospitality` |
| Fixna corporate | frontend/fixna-web | www.fixna.in | `identity`/`contact` (shared) | `platform` |

All modules live in one `platform_db` (one schema + Flyway history each).
Redeploying the backend redeploys every module; web deploys stay independent.

Shared TypeScript lives in `packages/fixna-brand` and
`packages/fixna-design-system` (`@fixna/brand`, `@fixna/design-system`).

## LocalBoost safety rule
LocalBoost module changes must preserve tenant isolation and the existing
`/api/v1/localboost/**` contract; AI remains advisory-only (no autonomous
spending or campaign launches).
