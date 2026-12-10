# Hospitality deployment (fixna-ecosystem)

Hospitality is a **module** of the consolidated `backend/platform-api`
(prefix `/api/v1/hospitality`, schema `hospitality`). There is no standalone
Hospitality API or `render-hospitality.yaml` anymore — the backend is shared
with the other products; only the web app deploys separately (Vercel).

| Unit | Path |
|------|------|
| API module | `backend/platform-api` (`in.fixna.platform.hospitality`) |
| Web | `frontend/hospitality-web` |
| Migrations | `backend/platform-api/src/main/resources/db/migration/hospitality/` |
| Production web origin | `https://hospitality.fixna.in` |

## Production URLs

| Surface | URL |
|---------|-----|
| Web | https://hospitality.fixna.in |
| API (shared platform-api host) | `https://<api-host>/api/v1/hospitality` |

There is no per-product API host anymore — `api.hospitality.fixna.in` (if
still pointed anywhere) must route to the shared platform-api, and the web
app talks to the module prefix only.

## Local run

```bash
docker compose up -d                              # platform_db on 127.0.0.1:5432 + Redis + Mailhog
npm run bootstrap:maven                           # once — installs fixna-platform-common
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local   # API on :8080
npm --prefix frontend/hospitality-web run dev     # web on :3002
```

`.env.local` (web): `NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1/hospitality`

## Pre-deploy

- [ ] `platform_db` provisioned (schemas created by `tools/platform/sql/create-platform-database.sql` before first boot)
- [ ] `FIXNA_JWT_SECRET` — 32+ character secret (shared platform-api secret, ≥32 bytes)
- [ ] `FIXNA_CORS_ALLOWED_ORIGINS` — the web origin, e.g. `https://hospitality.fixna.in`
- [ ] `SPRING_PROFILES_ACTIVE=prod`, `FIXNA_HSTS_ENABLED=true`
- [ ] Flyway `hospitality` V1–V5 applied (automatic on platform-api startup)

## API (Dokploy / Render — shared platform-api)

Blueprint: **`render-platform-api.yaml`** (or Dokploy image
`ghcr.io/fixna-in/platform-api:{dev,prod}` — see [`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md)).
This deploys the **shared** backend for all modules (one `platform_db`, one
schema per module) — there is no hospitality-only service or database.

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
docker run -p 8080:80 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e FIXNA_JWT_SECRET=... \
  -e FIXNA_CORS_ALLOWED_ORIGINS=https://hospitality.fixna.in \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/platform_db \
  -e DATABASE_USERNAME=platform_user \
  -e DATABASE_PASSWORD=... \
  -e SPRING_FLYWAY_USER=fixna_user \
  -e SPRING_FLYWAY_PASSWORD=... \
  fixna-platform-api
```

Health probes:
- Liveness: `GET /actuator/health`
- Readiness: `GET /api/v1/health/ready` (shared probe — the deploy health check)

`REDIS_URL` is optional at the platform level: no hospitality feature uses
Redis yet, and the Redis health contributor is disabled
(`management.health.redis.enabled=false` in `application.yml`), so deploys
pass on instances without a Redis service. Set `REDIS_URL` only when a Redis
instance is provisioned for the shared platform-api.

## Web (Vercel)

- **Root Directory:** `frontend/hospitality-web`
- **Framework:** Next.js (see `vercel.json`)
- Env: `NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/hospitality`,
  `NEXT_PUBLIC_APP_ENV=prod`. The value **must include `https://`** —
  `NEXT_PUBLIC_*` vars are baked into the client bundle at build time, and a
  schemeless host is resolved by the browser as a *path* on the web origin.
- Target domain (verify DNS before use): `hospitality.fixna.in`.

### Troubleshooting — login calls hit the web host instead of the API

Symptom: network tab shows login requests resolving under the web origin
(e.g. `https://hospitality.fixna.in/<api-host>/api/v1/hospitality/auth/login`,
HTTP 400). Cause: `NEXT_PUBLIC_API_BASE_URL` on Vercel is set to the API
hostname **without** `https://` (e.g. `<api-host>/api/v1/hospitality`).
Fix: set it to `https://<api-host>/api/v1/hospitality` and **redeploy** (env
vars are only re-read at build time). `src/lib/api-base.ts` prepends
`https://` to schemeless values as a safety net, but the full URL is the
canonical configuration. If the corrected cross-origin call is then blocked,
check `FIXNA_CORS_ALLOWED_ORIGINS` on the shared platform-api includes
`https://hospitality.fixna.in`.

## Database scripts

| Location | Purpose |
|----------|---------|
| `backend/platform-api/src/main/resources/db/migration/hospitality/V*.sql` | Flyway (auto) — V1 platform core, V2 subscriptions, V3 webhook events, V4 seed, V5 `platform_user` DML grants |
| `backend/platform-api/src/main/resources/db/seed/local-test-data.sql` | Local profile seed |

See [`docs/database/README.md`](../database/README.md).

## Post-deploy smoke test

1. `GET /api/v1/health/ready` on the shared API host → 200
2. Register → login under `/api/v1/hospitality/auth/*`
3. Access operations, guest experiences, service workflows, business configuration
4. Confirm no secrets in logs and CORS rejects other origins

## Safety rules

- Hospitality data stays in the `hospitality` schema — never merge migrations across schema directories
- Never deploy swagger UI in production (disabled via `application-prod.yml`)