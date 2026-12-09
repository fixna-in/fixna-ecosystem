# platform-api — consolidated backend (modular monolith)

Single Spring Boot application hosting all Fixna product modules
(localboost, consulting, hospitality, website-audit, invoice-assistant,
shared platform identity/contact/health) against one PostgreSQL database
(`platform_db`) with one schema per module.

## Build

Build context is the **repo root** (the image also builds
`backend/libs/fixna-platform-common`):

```bash
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api:local .
```

Required env at runtime (never commit secrets):

- `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` — app user
  `platform_user` (read/write DML only)
- `SPRING_FLYWAY_USER` / `SPRING_FLYWAY_PASSWORD` — DDL owner `fixna_user`
- `SPRING_PROFILES_ACTIVE=prod`, `FIXNA_JWT_SECRET`,
  `FIXNA_CORS_ALLOWED_ORIGINS`, `SERVER_PORT=80`

Provision the database/roles once with
`tools/platform/sql/create-platform-database.sql` (see guide in that file).

## CI / image publishing

`.github/workflows/build-apis.yml` builds and pushes
`ghcr.io/fixna-in/platform-api` (tags: `dev`/`prod` by branch,
`build-<run_number>`, short SHA) whenever files under
`backend/platform-api/**`, `backend/libs/fixna-platform-common/**` or the
root `pom.xml` change. Dokploy deployment is triggered via the
`DOKPLOY_HOOK_PLATFORM_API_DEV` secret when set.

Health: `GET /api/v1/health/ready`. Module APIs are prefixed, e.g.
`/api/v1/consulting/...`, `/api/v1/localboost/auth/...`.


<!-- build trigger: 2026-12-10 00:58:05 -->
