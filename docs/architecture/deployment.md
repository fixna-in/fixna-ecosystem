# Deployment architecture

Since the 2026-12-10 consolidation there is **one backend deployable**
(`platform-api`, a modular monolith) and **independently deployed web apps**.
The five standalone APIs and their `render-{product}.yaml` blueprints were
removed; the single blueprint is `render-platform-api.yaml`. Production
runs on Dokploy (Traefik, port 80) — see
[`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md) and
`backend/platform-api/README.md`.

## Overview

| Surface | Host | Blueprint / pipeline |
|---------|------|----------------------|
| Backend (all modules) | Dokploy (primary) / Render | `render-platform-api.yaml`; `.github/workflows/ci.yml` (`Platform API image` job) → `ghcr.io/fixna-in/platform-api` |
| Web apps (×6) | Vercel / Dokploy (`fixna-web`) | per-app root under `frontend/` |
| Database | PostgreSQL `platform_db` (one per environment) | schemas per module — see [database-isolation.md](database-isolation.md) |

## API (platform-api)

Monorepo Docker build with `dockerContext: .` at repo root so
`fixna-platform-common` is included. One Dockerfile, one image, port 80.

| Item | Value |
|------|-------|
| Dockerfile | `backend/platform-api/Dockerfile` |
| Health check | `/api/v1/health/ready` |
| Module prefixes | `/api/v1/{localboost,consulting,hospitality,website-audit,invoice-assistant}/**`; shared: `/api/v1/health/**`, `/api/v1/contact`, `/api/v1/platform/auth/**` |

Build locally:

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
npm run bootstrap:maven   # once — installs fixna-platform-common:1.0.0
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local
```

Required secrets (set in the deployment platform, never committed):
`FIXNA_JWT_SECRET`, `FIXNA_CORS_ALLOWED_ORIGINS`, `DATABASE_PASSWORD`
(`platform_user`), `SPRING_FLYWAY_PASSWORD` (`fixna_user`). See
[`.env.example`](../../.env.example).

## Web (Vercel / Dokploy)

| Product | Root directory | API env var |
|---------|----------------|-------------|
| LocalBoost | `frontend/localboost-web` | `NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/localboost` |
| Consulting | `frontend/consulting-web` | `NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/consulting` |
| Website Audit | `frontend/website-audit-web` | `NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/website-audit` |
| Invoice Assistant | `frontend/invoice-assistant-web` | `NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/invoice-assistant` |
| Hospitality | `frontend/hospitality-web` | `NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/hospitality` |
| Fixna (corporate) | `frontend/fixna-web` | `NEXT_PUBLIC_SITE_URL=https://www.fixna.in` (no API base) |

Each frontend calls **only its own module prefix** on the shared API host —
no cross-product API URLs. Clients tolerate legacy `…/api` values by
appending `/v1/{module}` automatically.

## CI

GitHub Actions (`.github/workflows/ci.yml`):

1. Bootstrap parent POM + `fixna-platform-common` (test & install)
2. Test + package `platform-api`; verify ≥40 migration files present
3. Build each web app separately (typecheck/test where configured)

`.github/workflows/ci.yml` (`Platform API image` job) builds/pushes the single
`ghcr.io/fixna-in/platform-api` image (pinned `linux/amd64`, no provenance
attestation) and triggers the Dokploy webhook on `dev`.

## Checklists

- [LocalBoost deployment](../deployment/localboost.md)
- [Consulting deployment](../deployment/consulting.md)
- [Website Audit deployment](../deployment/website-audit.md)
- [Invoice Assistant deployment](../deployment/invoice-assistant.md)
- [Hospitality deployment](../deployment/hospitality.md)
