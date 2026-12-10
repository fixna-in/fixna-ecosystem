# Consulting

Consulting firm operations platform — CRM through invoicing, client portal, and public website.

## Paths

| Layer | Location |
|-------|----------|
| API module | `backend/platform-api` (`in.fixna.platform.consulting`, prefix `/api/v1/consulting`, schema `consulting`) |
| Web | `frontend/consulting-web` |
| Deploy | shared `render-platform-api.yaml` (backend) + Vercel (web) — see [`docs/deployment/consulting.md`](../deployment/consulting.md) |
| Requirements | [`docs/implementation/`](../implementation/) |

## Status

MVP v1.0.0 — Phases 1–10 complete. Backend consolidated into `platform-api` (2026-12-10); see [`docs/implementation-status.md`](../implementation-status.md).

## Production

| Surface | URL |
|---------|-----|
| Web | https://consulting.fixna.in |
| API (shared host) | `https://<api-host>/api/v1/consulting` |

## Local run

```bash
docker compose up -d
npm run bootstrap:maven
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local   # :8080
npm --prefix frontend/consulting-web run dev             # :3001
```

Env for web:

```bash
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1/consulting
NEXT_PUBLIC_APP_ENV=local
```

## Build & test

```bash
npm run test:platform-api
npm run build:consulting
```

## Domain ownership

Clients, engagements, projects, tasks, milestones, meetings, proposals, invoices, portal, public site, consulting AI (mock provider).

See [architecture/product-boundaries.md](../architecture/product-boundaries.md).
