# Product boundaries

Each product is a **module** of the consolidated `backend/platform-api`
modular monolith with its **own PostgreSQL schema and Flyway history** inside
`platform_db`, plus its own independently deployed web app. Module code under
`in.fixna.platform.{module}` must never import another module's domain code.

## LocalBoost

| Layer | Path | Production URLs |
|-------|------|-----------------|
| API module | `backend/platform-api` (`in.fixna.platform.localboost`), prefix `/api/v1/localboost` | https://api.fixna.in |
| Web | `frontend/localboost-web` | https://app.fixna.in |
| Deploy | `render-platform-api.yaml` (shared backend) | Dokploy/Render (API) + Vercel (web) |
| Database | `platform_db` schema `localboost` | platform Postgres |

**Owns:** campaigns, businesses, leads, audiences, creatives, platform adapters, subscription billing, LocalBoost AI recommendations.

**Must not contain:** Consulting client/project/proposal/invoice domains; Website Audit domains; Invoice Assistant domains; Hospitality domains.

## Consulting

| Layer | Path | Planned URLs |
|-------|------|--------------|
| API module | `backend/platform-api` (`in.fixna.platform.consulting`), prefix `/api/v1/consulting` | https://api.fixna.in |
| Web | `frontend/consulting-web` | https://consulting.fixna.in |
| Deploy | `render-platform-api.yaml` (shared backend) | Dokploy/Render (API) + Vercel (web) |
| Database | `platform_db` schema `consulting` | platform Postgres |

**Owns:** clients, engagements, projects, tasks, milestones, meetings, proposals, invoices, client portal, public website, consulting AI assistant.

**Must not contain:** LocalBoost campaign/lead/advertising domains; Website Audit domains; Invoice Assistant domains; Hospitality domains.

## Website Audit

| Layer | Path | Production URLs |
|-------|------|-----------------|
| API module | `backend/platform-api` (`in.fixna.platform.websiteaudit`), prefix `/api/v1/website-audit` | https://api.fixna.in |
| Web | `frontend/website-audit-web` | https://websiteaudit.fixna.in |
| Deploy | `render-platform-api.yaml` (shared backend) | Dokploy/Render (API) + Vercel (web) |
| Database | `platform_db` schema `websiteaudit` | platform Postgres |

**Owns:** website audits, crawl jobs, findings, checks, remediation plans, AI fix suggestions.

**Must not contain:** LocalBoost domains; Consulting domains; Invoice Assistant domains; Hospitality domains.

## Invoice Assistant

| Layer | Path | Production URLs |
|-------|------|-----------------|
| API module | `backend/platform-api` (`in.fixna.platform.invoiceassistant`), prefix `/api/v1/invoice-assistant` | https://api.fixna.in |
| Web | `frontend/invoice-assistant-web` | https://invoice.fixna.in |
| Deploy | `render-platform-api.yaml` (shared backend) | Dokploy/Render (API) + Vercel (web) |
| Database | `platform_db` schema `invoiceassistant` | platform Postgres |

**Owns:** documents, extraction jobs, fields, confidence scores, review workflows, exports.

**Must not contain:** LocalBoost domains; Consulting domains; Website Audit domains; Hospitality domains.

## Hospitality

| Layer | Path | Production URLs |
|-------|------|-----------------|
| API module | `backend/platform-api` (`in.fixna.platform.hospitality`), prefix `/api/v1/hospitality` | https://api.fixna.in |
| Web | `frontend/hospitality-web` | https://hospitality.fixna.in |
| Deploy | `render-platform-api.yaml` (shared backend) | Dokploy/Render (API) + Vercel (web) |
| Database | `platform_db` schema `hospitality` | platform Postgres |

**Owns:** operations, guest experiences, service workflows, business configuration.

**Must not contain:** LocalBoost domains; Consulting domains; Website Audit domains; Invoice Assistant domains.

## Prohibited dependencies

Modules run in one JVM (`platform-api`), so package-level isolation is the
enforcement mechanism — module code must not import another module's domain
packages, repositories, or entities:

```
localboost module       ✗→  consulting / websiteaudit / invoiceassistant / hospitality
consulting module       ✗→  localboost / websiteaudit / invoiceassistant / hospitality
websiteaudit module     ✗→  any other product module
invoiceassistant module ✗→  any other product module
hospitality module      ✗→  any other product module
platform-common         ✗→  any product package
```

Allowed:

```
every module          →  fixna-platform-common (shared infrastructure only)
every module          →  in.fixna.platform.identity / common (shared platform surface)
cross-module needs    →  explicit service interfaces or domain events + DTOs
```

## User vs client (Consulting)

Platform **Users** (consultants, admins) authenticate via `/api/v1/auth`.

**Clients** are business entities. Client portal users link via `ClientPortalMembership`:

```
User → ClientPortalMembership → Client
```

Portal JWT includes a `clientId` claim; tenant scope still comes from authenticated context.

## Billing separation

| Product | Model |
|---------|-------|
| LocalBoost | Tenant → Subscription → Plan → usage limits |
| Consulting | Client → Engagement → Invoice → InvoiceLine → Payment |
| Website Audit | Tenant → Audit Jobs → Quota limits |
| Invoice Assistant | Tenant → Documents → Quota limits |
| Hospitality | Tenant → Subscription → Plan → usage limits |

Shared primitives (`PaymentProvider`, money types) may exist per product; subscription and invoice lifecycles stay separate.

See [ADR-006](../decisions/ADR-006-consulting-billing-boundary.md).
