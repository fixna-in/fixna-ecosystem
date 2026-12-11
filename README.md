# Fixna Ecosystem — Multi-Product Monorepo

Multiple products behind **one consolidated backend**. Each product is a **module** of `backend/platform-api` (modular monolith) with its own PostgreSQL schema inside one `platform_db`, plus its own independently deployed web app. See [`AGENTS.md`](AGENTS.md) and [`PLATFORM_API_ARCHITECTURE.md`](PLATFORM_API_ARCHITECTURE.md).



## Architecture

```text
                         FIXNA ECOSYSTEM
                               |
             +-----------------+------------------+
             |                 |                  |
        LocalBoost         Consulting        Hospitality
        Web + API          Web + API          Web + API
             |                 |                  |
        LocalBoost DB     Consulting DB      Hospitality DB
             \________________|_________________/
                               |
              backend/libs/fixna-platform-common
              (logging, security, CORS, errors — Java only)
```

| Principle | Detail |
|-----------|--------|
| **Isolation** | One schema per module inside `platform_db`; never merge migrations across schema directories |
| **Tenancy** | Multi-tenant; tenant ID from auth context, never from client input |
| **Deploy units** | One backend image (`platform-api`, Dokploy/Render); each web app on Vercel |
| **Shared code** | `fixna-platform-common` + shared `identity`/`contact`/`common` modules |

### Repository layout

```
fixna-ecosystem/
├── backend/
│   ├── libs/fixna-platform-common/   # Shared Java infrastructure
│   └── platform-api/                 # Consolidated backend (all product modules)
├── frontend/
│   ├── localboost-web/               # Next.js admin app
│   ├── consulting-web/               # Next.js admin + portal + public site
│   ├── website-audit-web/            # Next.js audit dashboard
│   ├── invoice-assistant-web/        # Next.js invoice review app
│   ├── hospitality-web/              # Next.js hospitality platform
│   └── fixna-web/                    # Corporate site
├── docs/                             # Architecture, deployment, requirements
├── scripts/                          # Dev lifecycle scripts
├── tools/                            # SQL, demo utilities
├── ai/                               # AI prompts/schemas (LocalBoost)
├── docker-compose.yml                # Local platform_db + Redis + Mailhog
└── render-platform-api.yaml          # Render blueprint — shared backend
```

Backend: `backend/platform-api` (all modules) + `backend/libs/fixna-platform-common`. Web: one app per product under `frontend/`. See [`docs/scaffolding.md`](docs/scaffolding.md).

---

## Products & technology

| Product | Domain | Backend module | Frontend | Status |
|---------|--------|---------------|----------|--------|
| **LocalBoost** | Campaigns, businesses, leads, analytics | `localboost` (`/api/v1/localboost`) | Next.js 16, React 19, TanStack Query | ✅ LIVE — https://app.fixna.in |
| **Consulting** | CRM, projects, meetings, proposals, invoicing, portal, public site, AI | `consulting` (`/api/v1/consulting`) | Next.js 16, React 19, TanStack Query | ✅ LIVE — https://consulting.fixna.in |
| **Website Audit** | Technical SEO, performance, accessibility, security | `websiteaudit` (`/api/v1/website-audit`) | Next.js 16, React 19, TanStack Query | ✅ LIVE — https://websiteaudit.fixna.in |
| **Invoice Assistant** | Invoice/receipt extraction, review, export | `invoiceassistant` (`/api/v1/invoice-assistant`) | Next.js 16, React 19, TanStack Query | ✅ LIVE — https://invoice.fixna.in |
| **Hospitality** | Hotel & hospitality operations | `hospitality` (`/api/v1/hospitality`) | Next.js 16, React 19, TanStack Query | ✅ LIVE — https://hospitality.fixna.in |

### Backend stack

- **Java 21** · **Spring Boot 3.5.6** · **PostgreSQL 18** · **Flyway** · **Port 80 (Traefik routing)**
- REST under `/api/v1/{module}/*` · JWT auth · RBAC · tenant-scoped data access
- Shared lib: [`backend/libs/fixna-platform-common`](backend/libs/fixna-platform-common) — request IDs, CORS, security headers, global errors, password config

### Frontend stack (all web apps)

- **Next.js 16.3.6** · **React 19** · **TypeScript 5**
- **TanStack Query** · **Axios** · **React Hook Form** · **Zod**
- npm workspaces at repo root (`frontend/*`); hoisted deps in root `node_modules/` (gitignored)

---

## URLs

### Production

| Product | Web (UI) | API base (shared platform-api host) |
|---------|----------|-------------------------------------|
| **LocalBoost** | https://app.fixna.in | `https://<api-host>/api/v1/localboost` |
| **Consulting** | https://consulting.fixna.in | `https://<api-host>/api/v1/consulting` |
| **Website Audit** | https://websiteaudit.fixna.in | `https://<api-host>/api/v1/website-audit` |
| **Invoice Assistant** | https://invoice.fixna.in | `https://<api-host>/api/v1/invoice-assistant` |
| **Hospitality** | https://hospitality.fixna.in | `https://<api-host>/api/v1/hospitality` |
| **Fixna (corporate)** | https://fixna.in | shared `identity`/`contact` surface |

There is no per-product API host anymore — deploy the shared backend once (Dokploy `api.platform.fixna.in` / Render `fixna-platform-api`) and point every web app at its module prefix. Full checklists: [`docs/deployment/README.md`](docs/deployment/README.md).

### Custom domain and CNAME configuration

Configure the following DNS records in the domain provider:

| Service | Hostname | Target | DNS record |
|---------|----------|--------|------------|
| LocalBoost web | `app.fixna.in` | Vercel deployment hostname | `CNAME` |
| Consulting web | `consulting.fixna.in` | Vercel deployment hostname | `CNAME` |
| Website Audit web | `websiteaudit.fixna.in` | Vercel deployment hostname | `CNAME` |
| Invoice Assistant web | `invoice.fixna.in` | Vercel deployment hostname | `CNAME` |
| Hospitality web | `hospitality.fixna.in` | Vercel deployment hostname | `CNAME` |
| Platform API (shared) | `api.platform.fixna.in` | Dokploy/Render service hostname | `CNAME` |

Do not use an IP address as the target.

Dokploy setup: attach the production domain to the **single** `platform-api` service (Traefik terminates HTTPS → container port 80). See [`docs/DOKPLOY_DEPLOY.md`](docs/DOKPLOY_DEPLOY.md).

Render setup (alternative host):

1. Open the `fixna-platform-api` web service and select **Settings → Custom Domains**.
2. Add the API hostname, for example `api.platform.fixna.in`.
3. Copy the value shown by Render for the domain verification record.
4. Add the returned verification record in the DNS provider.
5. Wait for DNS propagation and confirm that the domain shows HTTPS in Render.

Vercel setup:

1. Open the project and select **Settings → Domains**.
2. Add the web hostname, for example `localboost.fixna.in` or `consulting.fixna.in`.
3. Add the DNS records supplied by Vercel.
4. Wait for DNS verification before switching traffic to the new domain.

After the DNS records are verified, update the deployed application and frontend environment variables to use the final custom domains instead of the platform-provided hostnames.

### Health API

| Endpoint | Service | Response | Status |
|----------|---------|----------|--------|
| `/api/v1/health/ready` | platform-api (all modules) | Deployment readiness probe | `200` when ready; otherwise `503` |
| `/actuator/health` | platform-api | Spring Boot actuator health | `200` or `503` |

Example:

```bash
curl -i http://localhost:8080/api/v1/health/ready
curl -i http://localhost:8080/actuator/health
```

Use `/api/v1/health/ready` as the load-balancer / deployment health check — it is the `healthCheckPath` in `render-platform-api.yaml` and the Dokploy / Docker `HEALTHCHECK` probe.

### Local development

One backend on `127.0.0.1:8080` (compose-published); every web app points at its module prefix on that host.

| Product | Web (UI) | API base |
|---------|----------|----------|
| **LocalBoost** | http://localhost:3000 | http://localhost:8080/api/v1/localboost |
| **Consulting** | http://localhost:3001 | http://localhost:8080/api/v1/consulting |
| **Hospitality** | http://localhost:3002 | http://localhost:8080/api/v1/hospitality |
| **Website Audit** | http://localhost:3003 | http://localhost:8080/api/v1/website-audit |
| **Invoice Assistant** | http://localhost:3004 | http://localhost:8080/api/v1/invoice-assistant |

Database: `platform_db` @ `127.0.0.1:5432` (one schema per module).

**Optional containerized infrastructure** (from `docker compose up -d`):

| Service | URL / port |
|---------|------------|
| Redis | localhost:6379 |
| Mailhog UI | http://localhost:8025 |
| Mailhog SMTP | localhost:1025 |

### UI routes

**LocalBoost** (`frontend/localboost-web`)

| Route | Purpose |
|-------|---------|
| `/`, `/login`, `/register` | Landing & auth |
| `/dashboard` | Overview |
| `/businesses`, `/businesses/[id]` | Business management |
| `/campaigns`, `/campaigns/new`, `/campaigns/[id]` | Campaigns |
| `/leads` | Lead inbox |

**Consulting** (`frontend/consulting-web`)

| Route | Purpose |
|-------|---------|
| `/`, `/login`, `/register` | Admin landing & auth |
| `/clients` | CRM |
| `/projects` | Engagements, milestones, tasks |
| `/meetings` | Calendar / meetings |
| `/proposals` | Proposals |
| `/invoices` | Invoicing & payments |
| `/website` | Public site admin |
| `/site/[slug]` | Published tenant website |
| `/portal` | Client portal |
| `/ai` | AI assistant (mock provider) |

### API surface

All module routes live under `/api/v1/{module}/*`; the shared surface is
`/api/v1/health/**`, `/api/v1/contact`, `/api/v1/platform/auth/**`. See
[`API_COMPATIBILITY_REPORT.md`](API_COMPATIBILITY_REPORT.md).

| Prefix | Area |
|--------|------|
| `/api/v1/consulting/clients`, `/projects`, `/meetings`, `/proposals`, `/invoices` | Consulting CRM & delivery |
| `/api/v1/consulting/portal/auth`, `/portal` | Client portal |
| `/api/v1/consulting/public/sites` | Public website (unauthenticated) |
| `/api/v1/consulting/ai` | Consulting AI assistant (mock provider) |
| `/api/v1/localboost/{businesses,campaigns,leads,auth}` | LocalBoost |
| `/api/v1/website-audit/{auth,website-audits}` | Website Audit |
| `/api/v1/invoice-assistant/{auth,invoice-documents}` | Invoice Assistant |
| `/api/v1/hospitality/{auth,…}` | Hospitality |
| `/api/v1/health/ready`, `/actuator/health` | Health & readiness |

OpenAPI available in non-prod profiles.

---

## Build, test & run

### Prerequisites

- **Java 21** · **Maven 3.9+** · **Node.js 20+** · Docker (optional)

### 1. Optional containerized infrastructure

The APIs and web apps run as local processes and connect to native PostgreSQL.
Use Compose only if you also need the containerized Redis or Mailhog services:

```bash
docker compose up -d
```

### 2. Environment variables

Copy the root [`.env.example`](.env.example) to `.env` (never commit real secrets). There is **one backend**: `backend/platform-api`, configured by a single env set. Per-product integration deltas (Razorpay, file storage, AI mock) are module-scoped keys in that same env — see the product checklists in [`docs/deployment/`](docs/deployment/).

#### platform-api (`backend/platform-api`) — one env set for all modules

| Variable | Local value | Production value |
|----------|-------------|------------------|
| `SPRING_PROFILES_ACTIVE` | `local` | `prod` |
| `SERVER_PORT` | `80` (8080 via compose/nativ­e run) | `80` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/platform_db` | PostgreSQL connection string (`platform_db`) |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | `platform_user` / secret | `platform_user` / secret (never committed) |
| `SPRING_FLYWAY_USER` / `SPRING_FLYWAY_PASSWORD` | `fixna_user` / secret (optional locally) | `fixna_user` / secret |
| `FIXNA_JWT_SECRET` | dev secret, ≥32 bytes | ≥32 bytes, never committed |
| `FIXNA_CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:3001,http://localhost:3002,http://localhost:3003,http://localhost:3004` | All production web origins |
| `FIXNA_APP_ENV` | `local` | `prod` |
| `FIXNA_AI_PROVIDER` / `FIXNA_PLATFORM_MODE` | `mock` / `mock` | `mock` / `mock` |
| `FIXNA_BILLING_DEFAULT_PLAN` | `FREE` | `STARTER` |
| `FIXNA_FILE_STORAGE_PATH` | `./data/files` | Persistent volume path (see deployment checklists) |
| `FIXNA_RAZORPAY_*` | unset | LocalBoost billing keys when live billing is enabled |
| `REDIS_URL` | `redis://localhost:6379` | Redis service URL or omitted (Redis excluded from health) |
| `FIXNA_HSTS_ENABLED` | `false` | `true` |
| `FIXNA_JWT_ACCESS_TTL` / `FIXNA_JWT_REFRESH_TTL` | `PT15M` / `P7D` | `PT15M` / `P7D` |
| `FIXNA_RATE_LIMIT_PER_IP_PER_MINUTE` | `100` | `100` |
| `DB_POOL_MAX` / `DB_POOL_MIN` / `DB_CONN_TIMEOUT_MS` | `20` / `2` / `5000` | `50` / `10` / `2000` |
| `OTEL_EXPORTER_OTLP_ENABLED` | `false` | `false` |

#### Web apps (`frontend/*/.env.local`)

| Web app | Local `NEXT_PUBLIC_API_BASE_URL` | Production `NEXT_PUBLIC_API_BASE_URL` |
|---------|----------------------------------|----------------------------------------|
| localboost-web | `http://localhost:8080/api/v1/localboost` | `https://<api-host>/api/v1/localboost` |
| consulting-web | `http://localhost:8080/api/v1/consulting` | `https://<api-host>/api/v1/consulting` |
| hospitality-web | `http://localhost:8080/api/v1/hospitality` | `https://<api-host>/api/v1/hospitality` |
| website-audit-web | `http://localhost:8080/api/v1/website-audit` | `https://<api-host>/api/v1/website-audit` |
| invoice-assistant-web | `http://localhost:8080/api/v1/invoice-assistant` | `https://<api-host>/api/v1/invoice-assistant` |

`NEXT_PUBLIC_APP_ENV=local` locally, `prod` in production. Legacy `.../api` bases are upgraded automatically by the clients.

#### Environment templates

Root template: [`.env.example`](.env.example). Per-web templates: `frontend/*/.env.example`.
### 3. Bootstrap Maven (once per clone, or after platform-common changes)

Product APIs depend on `fixna-platform-common:1.0.0`. Install it before building a single product:

```bash
npm run bootstrap:maven
# or: scripts/bootstrap-maven.sh  (scripts/bootstrap-maven.cmd on Windows)
```

### 4. Install frontend dependencies (once)

```bash
npm install
```

### 5. Run the API

One backend for all products (`platform_db` @ `127.0.0.1:5432` from step 1):

```bash
# Native run (local profile) — API on :8080
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local

# …or containerized
docker compose up -d platform-api   # published on 127.0.0.1:8080
```

### 6. Run web apps

Copy each app's `.env.example` to `.env.local` (they already point at
`http://localhost:8080/api/v1/{module}`):

```bash
cp frontend/localboost-web/.env.example frontend/localboost-web/.env.local
cp frontend/consulting-web/.env.example frontend/consulting-web/.env.local 2>/dev/null || true
# …and so on for hospitality-web, website-audit-web, invoice-assistant-web
```

```bash
npm --prefix frontend/localboost-web run dev           # http://localhost:3000
npm --prefix frontend/consulting-web run dev           # http://localhost:3001
npm --prefix frontend/hospitality-web run dev          # http://localhost:3002
npm --prefix frontend/website-audit-web run dev        # http://localhost:3003
npm --prefix frontend/invoice-assistant-web run dev    # http://localhost:3004
```

### Build & test (all products)

```bash
npm run test:platform-common   # fixna-platform-common tests
npm run test:platform-api      # consolidated backend tests (all modules)
npm run package:platform-api   # JAR package
npm run build:all              # localboost-web + consulting-web (see ci.yml for all 6)
```

| Script | Action |
|--------|--------|
| `npm run bootstrap:maven` | Install parent POM + platform-common to local `.m2` |
| `npm run build:localboost` | Production build — LocalBoost web |
| `npm run build:consulting` | Production build — Consulting web |
| `npm run build:website-audit` | Production build — Website Audit web |
| `npm run build:invoice-assistant` | Production build — Invoice Assistant web |
| `npm run build:hospitality` | Production build — Hospitality web |
| `npm run build:fixna` | Production build — corporate site |
| `npm run test:platform-api` | Consolidated backend tests |
| `npm run test:platform-common` | Shared lib tests |

---

## Deployment

One backend deploy ships all modules; each web app deploys independently.

| Surface | Host | Blueprint / pipeline |
|---------|------|----------------------|
| Backend (all modules) | Dokploy (primary) / Render | [`render-platform-api.yaml`](render-platform-api.yaml) · `.github/workflows/ci.yml` (`Platform API image` job) → `ghcr.io/fixna-in/platform-api` |
| Web apps (×6) | Vercel / Dokploy (`fixna-web`) | per-app root under `frontend/` |
| Database | PostgreSQL `platform_db` (one per environment) | one schema per module — see [`docs/database/README.md`](docs/database/README.md) |

### API deploy (Docker)

One image, built from the repo root (context includes
`fixna-platform-common`), container port `80`, health `GET /api/v1/health/ready`:

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
```

Required production env vars: `SPRING_PROFILES_ACTIVE=prod`, `FIXNA_JWT_SECRET`, `FIXNA_CORS_ALLOWED_ORIGINS`, `SPRING_DATASOURCE_URL` (`platform_db`), `DATABASE_PASSWORD` (`platform_user`), `SPRING_FLYWAY_PASSWORD` (`fixna_user`). See [`.env.example`](.env.example) and [`docs/DOKPLOY_DEPLOY.md`](docs/DOKPLOY_DEPLOY.md).

### Web deploy (Vercel)

| Product | Root directory | `NEXT_PUBLIC_API_BASE_URL` |
|---------|----------------|----------------------------|
| LocalBoost | `frontend/localboost-web` | `https://<api-host>/api/v1/localboost` |
| Consulting | `frontend/consulting-web` | `https://<api-host>/api/v1/consulting` |
| Website Audit | `frontend/website-audit-web` | `https://<api-host>/api/v1/website-audit` |
| Invoice Assistant | `frontend/invoice-assistant-web` | `https://<api-host>/api/v1/invoice-assistant` |
| Hospitality | `frontend/hospitality-web` | `https://<api-host>/api/v1/hospitality` |
| Fixna (corporate) | `frontend/fixna-web` | `NEXT_PUBLIC_SITE_URL=https://www.fixna.in` (no API base) |

Full checklists: [`docs/deployment/localboost.md`](docs/deployment/localboost.md) · [`docs/deployment/consulting.md`](docs/deployment/consulting.md) · [`docs/deployment/website-audit.md`](docs/deployment/website-audit.md) · [`docs/deployment/invoice-assistant.md`](docs/deployment/invoice-assistant.md) · [`docs/deployment/hospitality.md`](docs/deployment/hospitality.md)

---

## Documentation

| Topic | Location |
|-------|----------|
| Agent guide | [`AGENTS.md`](AGENTS.md) |
| Architecture | [`docs/architecture.md`](docs/architecture.md) · [`docs/architecture/`](docs/architecture/) |
| Product guides | [`docs/products/`](docs/products/) |
| Scaffolding new products | [`docs/scaffolding.md`](docs/scaffolding.md) |
| Database migrations | [`docs/database/README.md`](docs/database/README.md) |
| Deployment | [`docs/deployment/`](docs/deployment/) |
| Implementation status | [`docs/implementation-status.md`](docs/implementation-status.md) |

**Rule:** each module has its own Flyway migration history — **never merge migrations** across schema directories (`platform`, `localboost`, `consulting`, `hospitality`, `websiteaudit`, `invoiceassistant`).
