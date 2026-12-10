# Deployment guides

Since the 2026-12-10 consolidation there is **one backend deployable**
(`backend/platform-api`, blueprint `render-platform-api.yaml` / Dokploy image
`ghcr.io/fixna-in/platform-api`) and **one web deployable per product**.
All modules share one `platform_db`; each module keeps its own schema and
Flyway history. The per-product `render-{product}.yaml` blueprints and the
standalone `backend/{product}-api` services were removed — do not recreate
them.

## Shared backend (platform-api)

| Item | Value |
|------|-------|
| Deployable | `backend/platform-api` (modular monolith, one JVM) |
| Blueprint / image | `render-platform-api.yaml` / `ghcr.io/fixna-in/platform-api:{dev,prod}` (see [`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md)) |
| Container port | `80` |
| Health check | `GET /api/v1/health/ready` (liveness: `GET /actuator/health`) |
| Database | one `platform_db` per environment; runtime user `platform_user`, Flyway DDL owner `fixna_user` |
| Required secrets | `FIXNA_JWT_SECRET` (≥32 chars), `FIXNA_CORS_ALLOWED_ORIGINS`, `DATABASE_PASSWORD`, `SPRING_FLYWAY_PASSWORD` — see [`.env.example`](../../.env.example) |

Deploying the backend once ships **all** modules; a product release is a web
deploy plus (when its module changed) a platform-api deploy.

## Products

| Product | API module prefix | Web (Vercel root) | Production web origin | Database docs | Checklist |
|---------|-------------------|-------------------|-----------------------|---------------|-----------|
| LocalBoost | `/api/v1/localboost` | `frontend/localboost-web` | `https://app.fixna.in` | [database/README.md](../database/README.md) | [localboost.md](localboost.md) |
| Consulting | `/api/v1/consulting` | `frontend/consulting-web` | `https://consulting.fixna.in` | [database/README.md](../database/README.md) | [consulting.md](consulting.md) |
| Website Audit | `/api/v1/website-audit` | `frontend/website-audit-web` | `https://websiteaudit.fixna.in` | [database/README.md](../database/README.md) | [website-audit.md](website-audit.md) |
| Invoice Assistant | `/api/v1/invoice-assistant` | `frontend/invoice-assistant-web` | `https://invoice.fixna.in` | [database/README.md](../database/README.md) | [invoice-assistant.md](invoice-assistant.md) |
| Hospitality | `/api/v1/hospitality` | `frontend/hospitality-web` | `https://hospitality.fixna.in` | [database/README.md](../database/README.md) | [hospitality.md](hospitality.md) |
| Fixna (corporate site) | shared `identity` + `contact` modules | `frontend/fixna-web` | `https://fixna.in` | [database/README.md](../database/README.md) | — (shared surface: `/api/v1/contact`, `/api/v1/platform/auth/**`) |

Each web app deploys independently on Vercel with its own root directory and
points **only at its own module prefix** on the shared API host:

```
NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/{module}
NEXT_PUBLIC_APP_ENV=prod
```

## Database scripts

Migrations live in the consolidated backend, one directory (and one Flyway
history) per schema — never merge across directories:

```
backend/platform-api/src/main/resources/db/migration/platform/          # V1–V4
backend/platform-api/src/main/resources/db/migration/localboost/        # V1–V12
backend/platform-api/src/main/resources/db/migration/consulting/        # V1–V9, V15, V17–V20
backend/platform-api/src/main/resources/db/migration/hospitality/       # V1–V5
backend/platform-api/src/main/resources/db/migration/websiteaudit/      # V1–V6
backend/platform-api/src/main/resources/db/migration/invoiceassistant/  # V1–V11
```

Flyway runs automatically on platform-api startup (one instance per schema).
Provision `platform_db` **before first boot** with
`tools/platform/sql/create-platform-database.sql`. See
[`docs/database/README.md`](../database/README.md).

## Local development

```bash
docker compose up -d                    # platform_db (127.0.0.1:5432) + Redis (6379) + Mailhog (1025/8025); API on 127.0.0.1:8080
npm run bootstrap:maven                 # once — installs fixna-platform-common
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local
```

Web ports (`.env.example`): localboost-web `3000`, consulting-web `3001`,
hospitality-web + fixna-web `3002`, website-audit-web `3003`,
invoice-assistant-web `3004`.

Shared pattern: [scaffolding.md](../scaffolding.md) ·
Deployment architecture: [architecture/deployment.md](../architecture/deployment.md)
