# LocalBoost deployment (fixna-ecosystem)

LocalBoost is a **module** of the consolidated `backend/platform-api`
(prefix `/api/v1/localboost`, schema `localboost`). There is no standalone
LocalBoost API or `render-localboost.yaml` anymore.

| Unit | Path |
|------|------|
| API module | `backend/platform-api` (`in.fixna.platform.localboost`) |
| Web | `frontend/localboost-web` |
| Migrations | `backend/platform-api/src/main/resources/db/migration/localboost/` |

## Pre-deploy

- [ ] `platform_db` provisioned (schemas created by `tools/platform/sql/create-platform-database.sql` before first boot)
- [ ] `FIXNA_JWT_SECRET` — 32+ character secret (shared platform-api secret)
- [ ] `FIXNA_CORS_ALLOWED_ORIGINS` — includes production web origin (e.g. `https://app.fixna.in`)
- [ ] `SPRING_PROFILES_ACTIVE=prod`
- [ ] Flyway `localboost` V1–V12 applied (automatic on platform-api startup)
- [ ] Razorpay keys set if live billing is enabled (`FIXNA_RAZORPAY_*`); webhook URL → `POST /api/v1/localboost/billing/webhooks/**`

## API (Dokploy / Render — shared platform-api)

Blueprint: **`render-platform-api.yaml`** (or Dokploy image
`ghcr.io/fixna-in/platform-api:{dev,prod}` — see [`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md))

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
docker run -p 8080:80 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e FIXNA_JWT_SECRET=... \
  -e FIXNA_CORS_ALLOWED_ORIGINS=https://app.fixna.in \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/platform_db \
  -e DATABASE_USERNAME=platform_user \
  -e DATABASE_PASSWORD=... \
  -e SPRING_FLYWAY_USER=fixna_user \
  -e SPRING_FLYWAY_PASSWORD=... \
  fixna-platform-api
```

Health probes:
- Liveness: `GET /actuator/health`
- Readiness: `GET /api/v1/health/ready` (shared probe; LocalBoost module probe at `/api/v1/localboost/health`)

## Web (Vercel)

- **Root Directory:** `frontend/localboost-web`
- **Framework:** Next.js (see `vercel.json`)
- Env:
  ```
  NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/localboost
  NEXT_PUBLIC_APP_ENV=prod
  ```

## Database scripts

| Location | Purpose |
|----------|---------|
| `backend/platform-api/src/main/resources/db/migration/localboost/V*.sql` | Flyway (auto) |
| `backend/platform-api/src/main/resources/db/seed/local-test-data.sql` | Local profile seed |

See [`docs/database/README.md`](../database/README.md).

## Post-deploy smoke test

1. `GET /api/v1/health/ready` → 200
2. Register tenant / login (`/api/v1/localboost/auth/*`)
3. Create business → campaign → launch (mock platform)
4. View leads and analytics dashboard

## Agent docs & rules

- [`AGENTS.md`](../../AGENTS.md)
- [`.cursor/products/localboost/`](../../.cursor/products/localboost/)
- [`docs/products/localboost/`](../../docs/products/localboost/)
- [`ai/localboost/prompts/`](../../ai/localboost/prompts/)

## Safety rules

- LocalBoost data stays in the `localboost` schema — never merge migrations across schema directories
- Never deploy swagger UI in production (disabled via `application-prod.yml`)
- AI cannot launch campaigns or spend money autonomously
