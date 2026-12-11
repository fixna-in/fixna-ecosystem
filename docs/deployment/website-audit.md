# Website Audit deployment (fixna-ecosystem)

Website Audit is a **module** of the consolidated `backend/platform-api`
(prefix `/api/v1/website-audit`, schema `websiteaudit`). There is no
standalone Website Audit API or `render-website-audit.yaml` anymore — the
backend is shared with the other products; only the web app deploys
separately (Vercel).

| Unit | Path |
|------|------|
| API module | `backend/platform-api` (`in.fixna.platform.websiteaudit`) |
| Web | `frontend/website-audit-web` |
| Migrations | `backend/platform-api/src/main/resources/db/migration/websiteaudit/` |
| Production web origin | `https://websiteaudit.fixna.in` |

## Production URLs

| Surface | URL |
|---------|-----|
| Web | https://websiteaudit.fixna.in |
| API (shared platform-api host) | `https://<api-host>/api/v1/website-audit` |

There is no per-product API host anymore — `api.websiteaudit.fixna.in` (if
still pointed anywhere) must route to the shared platform-api, and the web
app talks to the module prefix only.

## Local run

```bash
docker compose up -d                              # platform_db on 127.0.0.1:5432 + Redis + Mailhog
npm run bootstrap:maven                           # once — installs fixna-platform-common
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local   # API on :8080
npm --prefix frontend/website-audit-web run dev   # web on :3003
```

`.env.local` (web): `NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1/website-audit`

## Pre-deploy

- [ ] `platform_db` provisioned (schemas created by `tools/platform/sql/create-platform-database.sql` before first boot)
- [ ] `FIXNA_JWT_SECRET` — 32+ character secret (shared platform-api secret, ≥32 bytes)
- [ ] `FIXNA_CORS_ALLOWED_ORIGINS` — includes the production web origin (`https://websiteaudit.fixna.in`)
- [ ] `SPRING_PROFILES_ACTIVE=prod`, `FIXNA_HSTS_ENABLED=true`
- [ ] Flyway `websiteaudit` V1–V6 applied (automatic on platform-api startup)

## API (Dokploy / Render — shared platform-api)

Blueprint: **`render-platform-api.yaml`** (or Dokploy image
`ghcr.io/fixna-in/platform-api:{dev,prod}` — see [`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md)).
This deploys the **shared** backend for all modules (one `platform_db`, one
schema per module) — there is no website-audit-only service or database.

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
docker run -p 8080:80 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e FIXNA_JWT_SECRET=... \
  -e FIXNA_CORS_ALLOWED_ORIGINS=https://websiteaudit.fixna.in \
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

## Web (Vercel)

- **Root Directory:** `frontend/website-audit-web`
- **Framework:** Next.js
- Env:
  ```
  NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/website-audit
  NEXT_PUBLIC_APP_ENV=prod
  ```
- Target domain (verify DNS before use): `websiteaudit.fixna.in`.

## Database scripts

| Location | Purpose |
|----------|---------|
| `backend/platform-api/src/main/resources/db/migration/websiteaudit/V*.sql` | Flyway (auto) — V1 platform core, V2 audits, V3 jobs, V4 AI usage logs, V5 seed, V6 `platform_user` DML grants |
| `backend/platform-api/src/main/resources/db/seed/local-test-data.sql` | Local profile seed |

See [`docs/database/README.md`](../database/README.md).

## Post-deploy smoke test

1. `GET /api/v1/health/ready` on the shared API host → 200
2. Register → login under `/api/v1/website-audit/auth/*`
3. Submit an audit job → poll → open the generated report
4. Confirm no secrets in logs and CORS rejects other origins

## Safety rules

- Website Audit data stays in the `websiteaudit` schema — never merge migrations across schema directories
- Never deploy swagger UI in production (disabled via `application-prod.yml`)
- The audit worker runs inside the shared platform-api JVM — watch for SQLState 42501 (`permission denied for table website_audit_jobs`) if `platform_user` grants are missing; repair per [`docs/database/README.md`](../database/README.md)
