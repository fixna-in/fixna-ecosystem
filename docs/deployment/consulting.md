# Consulting deployment checklist

Consulting is a **module** of the consolidated `backend/platform-api`
(prefix `/api/v1/consulting`, schema `consulting`). There is no standalone
Consulting API or `render-consulting.yaml` anymore — the backend is shared
with the other products; only the web app deploys separately.

| Unit | Path |
|------|------|
| API module | `backend/platform-api` (`in.fixna.platform.consulting`) |
| Web | `frontend/consulting-web` |
| Migrations | `backend/platform-api/src/main/resources/db/migration/consulting/` |
| Production web origin | `https://consulting.fixna.in` |

See [`docs/database/README.md`](../database/README.md) for the migration
index, [`README.md`](README.md) for the shared topology, and
[`docs/architecture/deployment.md`](../architecture/deployment.md) for the
consolidated deployment architecture.

## Pre-deploy

- [ ] `platform_db` provisioned (schemas created by `tools/platform/sql/create-platform-database.sql` before first boot)
- [ ] `FIXNA_JWT_SECRET` — 32+ character secret (shared platform-api secret)
- [ ] `FIXNA_CORS_ALLOWED_ORIGINS` — includes production web origin(s) only (e.g. `https://consulting.fixna.in`)
- [ ] `SPRING_PROFILES_ACTIVE=prod`
- [ ] Flyway `consulting` migrations applied (automatic on platform-api startup)
- [ ] File storage path writable (`FIXNA_FILE_STORAGE_PATH`, default `./data/files`) — attach persistent storage (writable by the container's `appuser`, uid 10001) if uploads must survive redeploys

## API (Dokploy / Render — shared platform-api)

Blueprint: **`render-platform-api.yaml`** (or Dokploy image
`ghcr.io/fixna-in/platform-api:{dev,prod}` — see [`docs/DOKPLOY_DEPLOY.md`](../DOKPLOY_DEPLOY.md))

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
docker run -p 8080:80 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e FIXNA_JWT_SECRET=... \
  -e FIXNA_CORS_ALLOWED_ORIGINS=https://consulting.fixna.in \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/platform_db \
  -e DATABASE_USERNAME=platform_user \
  -e DATABASE_PASSWORD=... \
  -e SPRING_FLYWAY_USER=fixna_user \
  -e SPRING_FLYWAY_PASSWORD=... \
  fixna-platform-api
```

Health probes:
- Liveness: `GET /actuator/health`
- Readiness: `GET /api/v1/health/ready` (shared probe; Consulting module probe at `/api/v1/consulting/health`)

## Web (Vercel)

- **Root Directory:** `frontend/consulting-web`
- **Framework:** Next.js (see `vercel.json`)
- Env:
  ```
  NEXT_PUBLIC_API_BASE_URL=https://<api-host>/api/v1/consulting
  NEXT_PUBLIC_APP_ENV=prod
  ```

```bash
npm run build:consulting
```

## Database migrations

| Version | File |
|---------|------|
| V1 | Platform core (tenants, RBAC, auth) |
| V2 | CRM (clients, engagements) |
| V3 | Projects & tasks |
| V4 | Meetings |
| V5 | Proposals |
| V6 | Invoicing |
| V7 | Client portal |
| V8 | Public website |
| V9 | AI assistance |
| V15 | Tenant quotas |
| V17 | Subscriptions |
| V18 | Webhook events |
| V19 | Seed `fixna_user` |
| V20 | Grant `platform_user` DML (42501 repair) |

V10–V14 and V16 never existed in the `consulting` schema — the sequence is
scoped to this schema directory and gaps are normal. Full index:
[`docs/database/README.md`](../database/README.md).

## Post-deploy smoke test

1. `GET /api/v1/health/ready` → 200
2. Register a workspace user (or use seeded admin) under `/api/v1/consulting/auth/*`
3. Create client → project → proposal → invoice flow
4. Portal login with granted membership (`/api/v1/consulting/portal/auth/login`)
5. Public site at `/site/{slug}` after publishing in `/website`

## Safety rules

- Module data stays in the `consulting` schema — never merge migrations across schema directories
- Never deploy swagger UI in production (disabled via `application-prod.yml`)
- AI suggestions remain advisory-only — no autonomous client actions
