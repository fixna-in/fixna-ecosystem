# Invoice Assistant deployment (fixna-ecosystem)

Invoice Assistant is a **module** of the consolidated `backend/platform-api`
(prefix `/api/v1/invoice-assistant`, schema `invoiceassistant`). There is no
standalone Invoice Assistant API or `render-invoice-assistant.yaml` anymore —
the backend is shared with the other products; only the web app deploys
separately (Vercel).

| Unit | Path |
|------|------|
| API module | `backend/platform-api` (`in.fixna.platform.invoiceassistant`) |
| Web | `frontend/invoice-assistant-web` |
| Migrations | `backend/platform-api/src/main/resources/db/migration/invoiceassistant/` |
| Production web origin | `https://invoice.fixna.in` |

## Production URLs

| Surface | URL |
|---------|-----|
| Web | https://invoice.fixna.in |
| API (shared platform-api host) | `https://<api-host>/api/v1/invoice-assistant` |

There is no per-product API host anymore — `api.invoice.fixna.in` (if still
pointed anywhere) must route to the shared platform-api, and the web app
talks to the module prefix only.

## Local run

```bash
docker compose up -d                                # platform_db on 127.0.0.1:5432 + Redis + Mailhog
npm run bootstrap:maven                             # once — installs fixna-platform-common
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local   # API on :8080
npm --prefix frontend/invoice-assistant-web run dev # web on :3004
```

`.env.local` (web): `NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1/invoice-assistant`

## Pre-deploy

- [ ] `platform_db` provisioned (schemas created by `tools/platform/sql/create-platform-database.sql` before first boot)
- [ ] `FIXNA_JWT_SECRET` — 32+ character secret (shared platform-api secret, ≥32 bytes)
- [ ] `FIXNA_CORS_ALLOWED_ORIGINS` — the web origin, e.g. `https://invoice.fixna.in`
- [ ] `SPRING_PROFILES_ACTIVE=prod`, `FIXNA_HSTS_ENABLED=true`
- [ ] Flyway `invoiceassistant` V1–V11 applied (automatic on platform-api startup)
- [ ] `FIXNA_FILE_STORAGE_PATH=/var/data/invoice-files` with a persistent volume/disk attached to the **shared platform-api** service (see below)

## File storage — important

Uploaded PDFs are written to local disk (`FIXNA_FILE_STORAGE_PATH` →
`fixna.file-storage.base-path`, module default `./data/invoice-files`). The
shared platform-api container filesystem is **ephemeral**: attach a
**persistent volume/disk** to the platform-api service (e.g. mounted at
`/var/data`) and set `FIXNA_FILE_STORAGE_PATH=/var/data/invoice-files`
**before going live**, or uploads will be lost on redeploy/restart. The image
runs as non-root `appuser` (uid 10001) — make sure the volume is writable by
that user. Note the
consulting module binds the same `fixna.file-storage` property with its own
default (`./data/files`) — coordinate the path so the two modules do not
collide. For production, prefer private object storage behind the same
`FileStorage` interface.

## API (Dokploy / Render — shared platform-api)

Blueprint: **`render-platform-api.yaml`** (or Dokploy image
`ghcr.io/fixna-in/platform-api:{dev,prod}` — see [`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md)).
This deploys the **shared** backend for all modules (one `platform_db`, one
schema per module) — there is no invoice-assistant-only service or database.

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
docker run -p 8080:80 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e FIXNA_JWT_SECRET=... \
  -e FIXNA_CORS_ALLOWED_ORIGINS=https://invoice.fixna.in \
  -e FIXNA_FILE_STORAGE_PATH=/var/data/invoice-files \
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

- **Root Directory:** `frontend/invoice-assistant-web`
- **Framework:** Next.js
- Env:
  ```
  NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/invoice-assistant
  NEXT_PUBLIC_APP_ENV=prod
  ```
- Target domain (verify DNS before use): `invoice.fixna.in`.

## Database scripts

| Location | Purpose |
|----------|---------|
| `backend/platform-api/src/main/resources/db/migration/invoiceassistant/V*.sql` | Flyway (auto) — V1 platform core, V2 records, V3 documents, V4 jobs, V5 quotas, V6 auth columns, V7/V8 currency fixes, V9 subscriptions, V10 seed, V11 `platform_user` DML grants |
| `backend/platform-api/src/main/resources/db/seed/local-test-data.sql` | Local profile seed |

See [`docs/database/README.md`](../database/README.md).

## Post-deploy smoke test

1. `GET /api/v1/health/ready` on the shared API host → 200
2. Register → login under `/api/v1/invoice-assistant/auth/*`
3. Upload a PDF → extract → confirm a low‑confidence field → approve → export CSV
4. Confirm the original is only reachable via the authenticated `/content` endpoint and that cross‑tenant access returns 404

## Safety rules

- Invoice Assistant data stays in the `invoiceassistant` schema — never merge migrations across schema directories
- Never deploy swagger UI in production (disabled via `application-prod.yml`)
