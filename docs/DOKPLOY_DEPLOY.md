# Dokploy Deployment Handoff Guide

This guide details the deployment specifications for the **Fixna Ecosystem**
backend running on Dokploy (Hostinger VPS) with PostgreSQL 18
(`fixnainfra-postgresadmin-qfasaa`).

Since the 2026-12-10 consolidation there is **one backend deployable** —
`backend/platform-api`, a modular monolith hosting every product module
(localboost, consulting, hospitality, website-audit, invoice-assistant, plus
shared identity/contact/health) against **one** `platform_db` with one schema
per module. The five standalone per-product APIs (`consulting-api`,
`localboost-api`, `hospitality-api`, `website-audit-api`,
`invoice-assistant-api`), their images, their per-product databases
(`consulting_db`, `localboost_db`, …), and their domains
(`api.consulting.fixna.in`, …) are gone — do not recreate them. Each web app
still deploys independently (Vercel) against its module prefix on the shared
API host; see [`docs/deployment/README.md`](deployment/README.md).

---

## **Global Infrastructure Architecture**
- **Database Server**: `fixnainfra-postgresadmin-qfasaa:5432` (Internal Docker network only)
- **Reverse Proxy**: Traefik (manages public HTTPS routing to container port 80)
- **Container Port**: `80` (the single platform-api container listens on port 80)
- **Network Requirement**: The platform-api container must join the same internal Docker network as the PostgreSQL service.

---

## **Service Configuration**

### **Platform API (`platform-api`, consolidated modular monolith)**

- **Image Name**: `ghcr.io/fixna-in/platform-api`
- **Tags**: `prod`, `dev`, `build-<RUN_NUMBER>`, or `sha-<short-sha>` (e.g. `sha-b72a515`, **not** bare `b72a515`). Prefer rolling `dev`/`prod` in Dokploy.
- **Dokploy image (copy exactly)**: `ghcr.io/fixna-in/platform-api:dev` (dev) / `:prod` (main)
- **Container Port**: `80`
- **Domain**:
  - Production: `api.platform.fixna.in`
  - Development: `platform-api.dev.fixna.in`
- **Health Path**: `/api/v1/health/ready`
- **Database URL Format**:
  `postgresql://platform_user:<PASSWORD>@fixnainfra-postgresadmin-qfasaa:5432/platform_db`
  (Flyway DDL runs as `fixna_user` via `SPRING_FLYWAY_USER`/`SPRING_FLYWAY_PASSWORD` — see `backend/platform-api/README.md`)
- **Runtime Variables**:
  - `SPRING_PROFILES_ACTIVE` (`prod` or `dev`)
  - `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD`
  - `SPRING_FLYWAY_USER` / `SPRING_FLYWAY_PASSWORD`
  - `FIXNA_JWT_SECRET`
  - `FIXNA_CORS_ALLOWED_ORIGINS`
  - `SERVER_PORT=80`
- **Build-Time Variables**: None required
- **Architecture note**: CI builds `linux/amd64` only (no `v3`/`v4` micro-arch variant, no provenance attestation). If a pull fails with `no matching manifest for linux/amd64/v4`, the image was published by an older workflow — re-run the **Fixna Ecosystem CI** workflow (`Platform API image` job) on `dev`/`main` (or trigger `workflow_dispatch`) and pull the rolling `dev` tag; do not pin a bare short SHA.
- **Troubleshooting — `permission denied for table ...` (42501)**: if workers/boot logs show `ERROR: permission denied for table website_audit_jobs` (or any product table), `platform_user` is missing DML grants — provisioning ran after the first Flyway boot, or Flyway did not connect as `fixna_user` (`SPRING_FLYWAY_USER`), so the default-privilege grants never matched the table creator. Repair immediately as `fixna_user`: `psql -U fixna_user -d platform_db -f tools/platform/sql/repair-platform-grants.sql`, then verify with `tools/platform/sql/validate-platform-database.sql`. Redeploying the current image also self-repairs via per-schema grant migrations. Ensure both `platform_user` (datasource) and `fixna_user` (Flyway) env vars are set in Dokploy.
