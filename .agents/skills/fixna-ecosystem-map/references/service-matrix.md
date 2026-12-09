# Fixna Ecosystem — Service, Web & CI Matrix

## 1. Backend APIs (`backend/*`) — Java 21 / Spring Boot 3.5.6

| Service | Version | Local Port | DB (`local` / Dokploy) | Flyway | Health Endpoints | Notes |
|---|---|---|---|---|---|---|
| `fixna-platform-common` | `1.0.0` | — | — | — | — | Shared CORS, security headers, `RequestIdFilter`, `ApiError`/`GlobalExceptionHandler`, `PasswordConfig`, MDC logging, `billing` entities (`Subscription`, `WebhookEvent`) |
| `localboost-api` | `1.1.0` | `8080` | `localboost_db` (`5432`) | `V1`–`V11` | `/api/v1/health`, `/api/v1/health/readiness` | Businesses, campaigns, leads, analytics, mock platform adapters, advisory AI w/ daily quota, Razorpay billing/webhooks, Redis config |
| `consulting-api` | `1.2.0` | `8081` | `consulting_db` (`5433`) | `V1`–`V19` | `/api/v1/health`, `/api/v1/health/ready` | CRM, engagements/projects/milestones/tasks, meetings, proposals, BigDecimal invoicing + `ManualPaymentProvider`, client portal (`clientId` JWT claim), public site, `MockAiProvider`, plus embedded Website Audit (`V10`,`V12`) & Invoice Assist (`V11`,`V13`–`V16`) |
| `website-audit-api` | `1.1.0` | `8082` | `website_audit_db` (`5434`) | `V1`–`V5` | `/api/v1/health`, `/api/v1/health/ready` | Sync + async 202 bounded crawl jobs (25 pages, depth 2, 60s), SSRF/DNS-rebinding pinned-IP `WebsiteFetcher`, deterministic checks, CSP HTML report, advisory AI fixes |
| `invoice-assistant-api` | `1.1.0` | `8083` | `invoice_assistant_db` (`5435`) | `V1`–`V10` | `/api/v1/health`, `/api/v1/health/ready` | Private PDF intake (`<=10MB`, `%PDF-`, sha256 dedupe), PDFBox 3.0.3 extraction + OCR hook, `BigDecimal` `MoneyGrammar`, `ConfidenceGate`, confirm/approve/reject/post workflow, CSV/JSON export, retention & quota jobs |
| `hospitality-api` | `1.1.0` | `8084` | `hospitality_db` (`5436`) | `V1`–`V4` | `/api/v1/health`, `/api/v1/health/readiness` | Auth (`/register`, `/login`, `/refresh`), `/me`, health/readiness, rate limiting, Redis health disabled; no hospitality domain endpoints yet |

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
- `.github/workflows/ci.yml` (`main`, `develop`): runs `fixna-platform-common`, all 5 APIs (tests + package + migration count checks), and all 6 web app builds.
- `.github/workflows/build-apis.yml` (`main`, `dev`): path-filtered matrix building/pushing `ghcr.io/fixna-in/<product>-api` and triggering `DOKPLOY_HOOK_*_API_DEV` webhooks on `dev`.
- `.github/workflows/build-uis.yml` (`main`, `dev`): currently builds/pushes `frontend/fixna-web` only.
- `render-*.yaml` (5 files at root) + `env/*.env` (5 template files) + `tools/setup-all-databases.sql` + `docs/DOKPLOY_DEPLOY.md`.
