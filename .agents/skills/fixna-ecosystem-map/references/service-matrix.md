# Fixna Ecosystem — Service, Web & CI Matrix

## 1. Backend — `backend/platform-api` (consolidated modular monolith) — Java 21 / Spring Boot 3.5.6

One deployable, one `platform_db`, one schema + Flyway history per module. Local: `127.0.0.1:8080` (compose) / `:8080` native; container port `80`. Health: `GET /api/v1/health/ready` (shared probe) + `GET /actuator/health`.

| Module (`in.fixna.platform.*`) | Prefix | Schema | Flyway | Notes |
|---|---|---|---|---|
| `fixna-platform-common` (lib) | — | — | — | Shared CORS, security headers, `RequestIdFilter`, `ApiError`/`GlobalExceptionHandler`, `PasswordConfig`, MDC logging, `billing` entities (`Subscription`, `WebhookEvent` → `platform` schema via `hibernate.default_schema`) |
| `localboost` | `/api/v1/localboost` | `localboost` | `V1`–`V12` | Businesses, campaigns, leads, analytics, mock platform adapters, advisory AI w/ daily quota, Razorpay billing/webhooks |
| `consulting` | `/api/v1/consulting` | `consulting` | `V1`–`V9`, `V15`, `V17`–`V20` | CRM, engagements/projects/milestones/tasks, meetings, proposals, BigDecimal invoicing + `ManualPaymentProvider`, client portal (`clientId` JWT claim), public site, `MockAiProvider` |
| `websiteaudit` | `/api/v1/website-audit` | `websiteaudit` | `V1`–`V6` | Sync + async 202 bounded crawl jobs (25 pages, depth 2, 60s), SSRF/DNS-rebinding pinned-IP `WebsiteFetcher`, deterministic checks, CSP HTML report, advisory AI fixes |
| `invoiceassistant` | `/api/v1/invoice-assistant` | `invoiceassistant` | `V1`–`V11` | Private PDF intake (`<=10MB`, `%PDF-`, sha256 dedupe), PDFBox 3.0.3 extraction + OCR hook, `BigDecimal` `MoneyGrammar`, `ConfidenceGate`, confirm/approve/reject/post workflow, CSV/JSON export, retention & quota jobs |
| `hospitality` | `/api/v1/hospitality` | `hospitality` | `V1`–`V5` | Auth (`/register`, `/login`, `/refresh`), `/me`, rate limiting, Redis health disabled; operations, guest experiences, service workflows, business configuration |
| `identity` + `contact` (shared) | `/api/v1/platform/auth/**`, `/api/v1/contact` | `platform` | `V1`–`V4` | Corporate identity/auth + contact form (fixna-web) |

## 2. Frontend Apps (`frontend/*`) & Shared Packages (`packages/*`)

| App / Package | Package Name | Dev Port | Styling | Auth Token Storage |
|---|---|---|---|---|
| `packages/fixna-brand` | `@fixna/brand` | — | SVG component (`BrandMark`) | — |
| `packages/fixna-design-system` | `@fixna/design-system` | — | `tokens.css`, `base.css`, `tailwind-theme.css`, `ThemeProvider`, `ThemeToggle` | `localStorage["fixna.theme"]` |
| `frontend/localboost-web` | `@fixna/localboost-web` | `3000` | Plain CSS (`@fixna/design-system`) | Access token in memory; refresh token in `localStorage["fixna.refreshToken"]` |
| `frontend/consulting-web` | `@fixna/consulting-web` | `3001` | Plain CSS (`@fixna/design-system`) | Staff: in-memory + `fixna.consulting.refreshToken`; Portal: separate Axios client + `fixna.portal.refreshToken` |
| `frontend/website-audit-web` | `@fixna/website-audit-web` | `3003` | Tailwind v4 + `tokens.css`/`tailwind-theme.css` | `accessToken` + `refreshToken` in `localStorage` |
| `frontend/invoice-assistant-web` | `@fixna/invoice-assistant-web` | `3004` | Tailwind v4 + `tokens.css`/`tailwind-theme.css` | `accessToken` + `refreshToken` in `localStorage` |
| `frontend/hospitality-web` | `@fixna/hospitality-web` | `3002` (pkg script; README lists `3005`) | Tailwind v4 + `tokens.css`/`tailwind-theme.css` | `AuthProvider` (`fetch`) + `localStorage` (`accessToken`, `refreshToken`) |
| `frontend/fixna-web` | `@fixna/web` | `3002` | Plain CSS (`@fixna/design-system`) | Public corporate site (11 routes, `/api/contact` Google Sheets + mailto fallback) |

## 3. CI/CD & Deployment Configs
- `.github/workflows/ci.yml` (`main`, `develop`, `dev`) — the single pipeline (consolidated 2026-12-11; former `build-apis.yml`/`build-uis.yml` deleted): a `changes` job path-gates everything, validation runs `fixna-platform-common`, the consolidated `platform-api` (tests + package + migration count checks) and all 6 web app builds; on push/dispatch to `main`/`dev` it then builds/pushes the `ghcr.io/fixna-in/platform-api` image (`DOKPLOY_HOOK_PLATFORM_API_DEV` on `dev`) and the `frontend/fixna-web` image (`DOKPLOY_DEPLOY_HOOK` on `dev`), and ends with a `CI gate` aggregator check.
- `render-platform-api.yaml` (single root blueprint) + `.env.example` + `tools/platform/sql/*.sql` + `docs/DOKPLOY_DEPLOY.md`.
