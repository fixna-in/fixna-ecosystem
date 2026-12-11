# LocalBoost

Marketing and lead-generation platform for local businesses.

## Paths

| Layer | Location |
|-------|----------|
| API module | `backend/platform-api` (`in.fixna.platform.localboost`, prefix `/api/v1/localboost`, schema `localboost`) |
| Web | `frontend/localboost-web` |
| Deploy | shared `render-platform-api.yaml` (backend) + Vercel (web) — see [`docs/deployment/localboost.md`](../deployment/localboost.md) |
| AI prompts/schemas | `ai/localboost/` |
| Product docs | [`docs/products/localboost/`](./localboost/) |

## Production

| Surface | URL |
|---------|-----|
| Web | https://app.fixna.in |
| API (shared host) | `https://<api-host>/api/v1/localboost` |

Backend consolidated into `platform-api` (2026-12-10); see [`docs/implementation-status.md`](../implementation-status.md).

## Local run

```bash
docker compose up -d
npm run bootstrap:maven
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local   # :8080
npm --prefix frontend/localboost-web run dev             # :3000
```

Env: copy `frontend/localboost-web/.env.example` → `.env.local`

## Build & test

```bash
npm run test:platform-api
npm run build:localboost
```

## Domain ownership

Campaigns, businesses, leads, audiences, creatives, subscription billing, platform ad adapters, LocalBoost AI.

See [architecture/product-boundaries.md](../architecture/product-boundaries.md).
