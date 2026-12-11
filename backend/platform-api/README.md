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
**Order matters:** provision *before* the first boot, and keep
`SPRING_FLYWAY_USER=fixna_user` — see Troubleshooting.

## Troubleshooting

**`permission denied for table ...` (SQLState 42501) at runtime, e.g. the
website-audit worker failing every tick on `website_audit_jobs`:**
`platform_user` has schema `USAGE` but no table grants. Provisioning only
grants tables that exist when it runs; later tables rely on
`ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user` matching the role Flyway
actually connected as. If the DB was provisioned after the first boot, or
Flyway ran as another creator (e.g. `postgres`), grants are missing on all
six schemas while boot still succeeds. Fix without redeploying — run as
`fixna_user` (or a superuser):

```bash
psql -U fixna_user -d platform_db -v ON_ERROR_STOP=1 \
  -f tools/platform/sql/repair-platform-grants.sql
```

Redeploying the current image also repairs automatically (per-schema grant
migrations: platform V4, localboost V12, consulting V20, hospitality V5,
websiteaudit V6, invoiceassistant V11). Verify with
`tools/platform/sql/validate-platform-database.sql` (expect 0 rows under
“Privileges spot-check: ALL product schemas”).

## CI / image publishing

`.github/workflows/ci.yml` (the `Platform API image` job, after the
`Platform API — test & package` validation job passes) builds and pushes
`ghcr.io/fixna-in/platform-api` (tags: `dev`/`prod` by branch,
`build-<run_number>`, `sha-<short-sha-7>` — e.g. `sha-b72a515`; there is
**no** bare-short-SHA tag like `b72a515`) whenever files under
`backend/platform-api/**`, `backend/libs/fixna-platform-common/**` or the
root `pom.xml` change. Dokploy deployment is triggered via the
`DOKPLOY_HOOK_PLATFORM_API_DEV` secret when set.

In Dokploy, set the image to the rolling tag
`ghcr.io/fixna-in/platform-api:dev` (or `:prod` on `main`) so redeploys
always pull the latest published build. The workflow pins
`platforms: linux/amd64` with `provenance: false`; do not remove those —
without them Buildx stamps the runner's `v3` micro-arch variant (plus a
provenance attestation) into the manifest list and hosts requesting
`linux/amd64/v4` fail with `no matching manifest for linux/amd64/v4`.

Health: `GET /api/v1/health/ready`. Module APIs are prefixed, e.g.
`/api/v1/consulting/...`, `/api/v1/localboost/auth/...`.


<!-- build trigger: 2026-12-10 00:58:05 -->
