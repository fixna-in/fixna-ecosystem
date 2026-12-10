# Dokploy Deployment Handoff Guide

This guide details the deployment specifications for all backend services in the **Fixna Ecosystem** running on Dokploy (Hostinger VPS) with PostgreSQL 18 (`fixnainfra-postgresadmin-qfasaa`).

---

## **Global Infrastructure Architecture**
- **Database Server**: `fixnainfra-postgresadmin-qfasaa:5432` (Internal Docker network only)
- **Reverse Proxy**: Traefik (manages public HTTPS routing to container port 80)
- **Container Port**: `80` (All backend services listen on port 80 inside their container)
- **Network Requirement**: Every application container must join the same internal Docker network as the PostgreSQL service.

---

## **Service Configurations**

### **1. Consulting API (`consulting-api`)**
- **Image Name**: `ghcr.io/fixna-in/consulting-api`
- **Tags**: `prod` (for main), `dev` (for dev), `build-<RUN_NUMBER>` (incremental build version), or `sha-<short-sha>` (e.g. `sha-b72a515` — **not** the bare short SHA `b72a515`). Prefer the rolling `dev`/`prod` tag in Dokploy so pulls always resolve to the latest published image.
- **Container Port**: `80`
- **Domain**: 
  - Production: `api.consulting.fixna.in`
  - Development: `consulting-api.dev.fixna.in`
- **Health Path**: `/api/v1/health/ready`
- **Database URL Format**: 
  `postgresql://consulting_user:<PASSWORD>@fixnainfra-postgresadmin-qfasaa:5432/consulting_db`
- **Runtime Variables**:
  - `SPRING_PROFILES_ACTIVE` (`prod` or `dev`)
  - `POSTGRES_PASSWORD`
  - `FIXNA_JWT_SECRET`
  - `FIXNA_CORS_ALLOWED_ORIGINS`
- **Build-Time Variables**: None required

---

### **2. LocalBoost API (`localboost-api`)**
- **Image Name**: `ghcr.io/fixna-in/localboost-api`
- **Tags**: `prod`, `dev`, `build-<RUN_NUMBER>`, or `sha-<short-sha>` (e.g. `sha-b72a515`, **not** bare `b72a515`). Prefer rolling `dev`/`prod` in Dokploy.
- **Container Port**: `80`
- **Domain**: 
  - Production: `api.localboost.fixna.in`
  - Development: `localboost-api.dev.fixna.in`
- **Health Path**: `/api/v1/health/readiness`
- **Database URL Format**: 
  `postgresql://localboost_user:<PASSWORD>@fixnainfra-postgresadmin-qfasaa:5432/localboost_db`
- **Runtime Variables**:
  - `SPRING_PROFILES_ACTIVE` (`prod` or `dev`)
  - `POSTGRES_PASSWORD`
  - `FIXNA_JWT_SECRET`
  - `FIXNA_CORS_ALLOWED_ORIGINS`
  - `REDIS_URL` (optional)
- **Build-Time Variables**: None required

---

### **3. Hospitality API (`hospitality-api`)**
- **Image Name**: `ghcr.io/fixna-in/hospitality-api`
- **Tags**: `prod`, `dev`, `build-<RUN_NUMBER>`, or `sha-<short-sha>` (e.g. `sha-b72a515`, **not** bare `b72a515`). Prefer rolling `dev`/`prod` in Dokploy.
- **Container Port**: `80`
- **Domain**: 
  - Production: `api.hospitality.fixna.in`
  - Development: `hospitality-api.dev.fixna.in`
- **Health Path**: `/api/v1/health/readiness`
- **Database URL Format**: 
  `postgresql://hospitality_user:<PASSWORD>@fixnainfra-postgresadmin-qfasaa:5432/hospitality_db`
- **Runtime Variables**:
  - `SPRING_PROFILES_ACTIVE` (`prod` or `dev`)
  - `POSTGRES_PASSWORD`
  - `FIXNA_JWT_SECRET`
  - `FIXNA_CORS_ALLOWED_ORIGINS`
- **Build-Time Variables**: None required

---

### **4. Website Audit API (`website-audit-api`)**
- **Image Name**: `ghcr.io/fixna-in/website-audit-api`
- **Tags**: `prod`, `dev`, `build-<RUN_NUMBER>`, or `sha-<short-sha>` (e.g. `sha-b72a515`, **not** bare `b72a515`). Prefer rolling `dev`/`prod` in Dokploy.
- **Container Port**: `80`
- **Domain**: 
  - Production: `api.website-audit.fixna.in`
  - Development: `website-audit-api.dev.fixna.in`
- **Health Path**: `/api/v1/health/ready`
- **Database URL Format**: 
  `postgresql://website_audit_user:<PASSWORD>@fixnainfra-postgresadmin-qfasaa:5432/website_audit_db`
- **Runtime Variables**:
  - `SPRING_PROFILES_ACTIVE` (`prod` or `dev`)
  - `POSTGRES_PASSWORD`
  - `FIXNA_JWT_SECRET`
  - `FIXNA_CORS_ALLOWED_ORIGINS`
- **Build-Time Variables**: None required

---

### **5. Invoice Assistant API (`invoice-assistant-api`)**
- **Image Name**: `ghcr.io/fixna-in/invoice-assistant-api`
- **Tags**: `prod`, `dev`, `build-<RUN_NUMBER>`, or `sha-<short-sha>` (e.g. `sha-b72a515`, **not** bare `b72a515`). Prefer rolling `dev`/`prod` in Dokploy.
- **Container Port**: `80`
- **Domain**: 
  - Production: `api.invoice-assistant.fixna.in`
  - Development: `invoice-assistant-api.dev.fixna.in`
- **Health Path**: `/api/v1/health/ready`
- **Database URL Format**: 
  `postgresql://invoice_assistant_user:<PASSWORD>@fixnainfra-postgresadmin-qfasaa:5432/invoice_assistant_db`
- **Runtime Variables**:
  - `SPRING_PROFILES_ACTIVE` (`prod` or `dev`)
  - `POSTGRES_PASSWORD`
  - `FIXNA_JWT_SECRET`
  - `FIXNA_CORS_ALLOWED_ORIGINS`
- **Build-Time Variables**: None required
- **Dokploy image (copy exactly)**: `ghcr.io/fixna-in/invoice-assistant-api:dev` (dev) / `:prod` (main). Do **not** use a bare short SHA (`b72a515`) — CI tags are `sha-<short-sha>`.

---

### **6. Platform API (`platform-api`, consolidated modular monolith)**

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
- **Architecture note**: CI builds `linux/amd64` only (no `v3`/`v4` micro-arch variant, no provenance attestation). If a pull fails with `no matching manifest for linux/amd64/v4`, the image was published by an older workflow — re-run **Build & Push API Images** on `dev`/`main` (or trigger `workflow_dispatch`) and pull the rolling `dev` tag; do not pin a bare short SHA.
- **Troubleshooting — `permission denied for table ...` (42501)**: if workers/boot logs show `ERROR: permission denied for table website_audit_jobs` (or any product table), `platform_user` is missing DML grants — provisioning ran after the first Flyway boot, or Flyway did not connect as `fixna_user` (`SPRING_FLYWAY_USER`), so the default-privilege grants never matched the table creator. Repair immediately as `fixna_user`: `psql -U fixna_user -d platform_db -f tools/platform/sql/repair-platform-grants.sql`, then verify with `tools/platform/sql/validate-platform-database.sql`. Redeploying the current image also self-repairs via per-schema grant migrations. Ensure both `platform_user` (datasource) and `fixna_user` (Flyway) env vars are set in Dokploy.
