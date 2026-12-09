# Backend Consolidation Assessment — Fixna Ecosystem

## 1. Executive Summary

This document records the state of the Fixna Ecosystem backend discovered during Phase 1 of the modular monolith migration. The goal is to consolidate the six Spring Boot APIs into one deployable application (`backend/platform-api`) while preserving all existing functionality, API contracts, business logic, database integrity, security, and test coverage.

**Status**: The repository already contains a new `backend/platform-api` module, its Dockerfile, config, and a flat Flyway migration directory. The root POM already includes `platform-api` as a module. This file documents the existing architecture, target architecture, module inventory, database inventory, risks, and migration sequence without modifying any service code.

## 2. Existing Architecture

### 2.1 Build Configuration

All services share Java 21 / Spring Boot 3.5.6 via the root POM (`in.fixna:fixna-ecosystem:1.0.0`, `flyway 11.20.0`, `lombok 1.18.40`). Per-module POMs:

| Artifact | Version | Key Dependencies |
|---|---|---|
| `fixna-platform-common` | `1.0.0` | Shared CORS, security headers, RequestIdFilter, ApiError/GlobalExceptionHandler, PasswordConfig, MDC logging, billing entities (`Subscription`, `WebhookEvent`) |
| `fixna-localboost-api` | `1.1.0` | web, security, validation, data-jpa, actuator, micrometer tracing, OpenTelemetry, log4j2, PostgreSQL, Flyway, jjwt 0.12.6, razorpay-java, org.json, springdoc 2.8.13, testcontainers |
| `fixna-consulting-api` | `1.2.0` | web, security, validation, data-jpa, actuator, log4j2, PostgreSQL, Flyway, jjwt 0.12.6, pdfbox 3.0.3, springdoc 2.8.13, testcontainers |
| `fixna-hospitality-api` | `1.1.0` | web, security, validation, data-jpa, actuator, log4j2, PostgreSQL, Flyway, jjwt 0.12.6, springdoc 2.8.13, testcontainers |
| `fixna-website-audit-api` | `1.1.0` | Same stack as above without Redis |
| `fixna-invoice-assistant-api` | `1.1.0` | web, security, validation, data-jpa, actuator, log4j2, PostgreSQL, Flyway, jjwt 0.12.6, pdfbox 3.0.3, springdoc 2.8.13, testcontainers |
| `fixna-platform-api` (new) | `1.0.0` | Union of LocalBoost + Consulting deps; includes pdfbox, razorpay, Redis |

### 2.2 Application Entrypoints

| Class | Package | Notes |
|---|---|---|
| `ConsultingApplication` | `in.fixna.platform` | `@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration)`, `@EnableScheduling` |
| `HospitalityApplication` | `in.fixna.platform` | Same exclusion; static block reads `REDIS_URL` |
| `InvoiceAssistantApplication` | `in.fixna.invoiceassistant` | `@EnableScheduling` |
| `FixnaApplication` | `in.fixna.platform` (LocalBoost) | `@EntityScan` / `@EnableJpaRepositories` on `in.fixna.platform`; static block reads `REDIS_URL` |
| `PlatformApplication` | `in.fixna.platform` (new) | `@EnableJpaRepositories` / `@EntityScan` on `in.fixna.platform` |
| `WebsiteAuditApplication` | `in.fixna.websiteaudit` | `@EnableScheduling` |

### 2.3 Module Inventory

**LocalBoost** (`localboost-api`, package `in.fixna.platform.*`): auth, business, campaign, common, localboost, notification, platform, tenant, user. Flyway V1–V11.
**Consulting** (`consulting-api`, package `in.fixna.platform.*`): identity/auth, consulting (client, engagement, invoice, meeting, portal, profile, project, proposal, publicsite, testimonial), invoiceassist, websiteaudit, ai, scheduling. Flyway V1–V19 (includes website-audit and invoice-assist modules inside Consulting).
**Hospitality** (`hospitality-api`, package `in.fixna.platform.hospitality.*`): auth, common, config, observability, tenant, web. Flyway V1–V4.
**Website Audit** (`website-audit-api`, package `in.fixna.websiteaudit.*`): ai, audit, auth, check, config, fetcher, health, job, membership, report, security, tenant, web. Flyway V1–V5.
**Invoice Assistant** (`invoice-assistant-api`, package `in.fixna.invoiceassistant.*`): audit, auth, config, document, file, health, invoice, membership, security, tenant, web. Flyway V1–V10.

### 2.4 Security and Scheduling

| Area | Current State | Notes |
|---|---|---|
| JWT config | `JwtProperties`, `JwtService` per API (mostly duplicated) | `jjwt` 0.12.6 across all APIs |
| Refresh tokens | `RefreshToken` entity + repository per API | LocalBoost: `findByTokenHashAndRevokedFalse`; collisions on `token_hash` if same-second hashing |
| SecurityFilterChain | `SecurityConfig` bean per API | Each registers `JwtAuthenticationFilter`, `RequestIdFilter`, session STATELESS, CORS from env |
| Tenant isolation | `tenant_id` column on most tables; queries filter by `tenantId` | `TenantContext.hasPermission()` returns `true` unconditionally (known quirk) |
| CORS | `FIXNA_CORS_ALLOWED_ORIGINS` env; allowed origins per API | Duplicate configs across APIs |
| Scheduling | Consulting: `InvoiceDocumentJobWorker` (10s poll), `TenantQuotaResetJob`, `InvoiceRetentionJob`; Website Audit: `WebsiteAuditJobWorker` (3s fixed-delay); Invoice Assistant: same jobs as Consulting | Job class names collide across products |

### 2.5 Module and Database Inventory

**Package structures (observed):**
- **LocalBoost**: `in.fixna.platform.auth`, `business`, `campaign`, `common`, `localboost`, `notification`, `platform`, `tenant`, `user`
- **Consulting**: `in.fixna.platform.identity.auth`, `consulting` (client, engagement, invoice, meeting, portal, profile, project, proposal, publicsite, testimonial, service), `invoiceassist`, `websiteaudit`, `ai`, `audit`, `billing`, `scheduling`, `tenancy`, `rbac`
- **Hospitality**: `in.fixna.platform.hospitality.*` (auth, common, config, observability, tenant, web)
- **Website Audit**: `in.fixna.websiteaudit.*` (ai, audit, auth, check, config, fetcher, health, job, membership, report, security, tenant, web)
- **Invoice Assistant**: `in.fixna.invoiceassistant.*` (audit, auth, config, document, file, health, invoice, membership, security, tenant, web)
- **Platform (new skeleton)**: `in.fixna.platform.auth` (controller/model/repository/service/web), `in.fixna.platform.contact`

**Flyway migrations (source of truth per service):**
- LocalBoost V1–V11; Consulting V1–V19; Hospitality V1–V4; Website Audit V1–V5; Invoice Assistant V1–V10.
- The new `platform-api` migration directory currently contains a flat copy of all five products' files with overlapping versions (multiple `V1`, `V2`, `V3`, `V4` … `V10`) that **cannot run** as-is.

**Redis:** Consulting/Invoice Assistant poll jobs; Hospitality reads `REDIS_URL` at startup. Local dev `docker-compose.yml` provides Redis + Mailhog only; all APIs connect to shared PostgreSQL directly.

**Docker/CI:** Each API has its own Dockerfile (repo-root build context, port 80 behind Traefik). `backend/platform-api/Dockerfile` exists with multi-stage build and `/api/v1/health/ready` healthcheck. CI (`.github/workflows/ci.yml`) tests `platform-common` + all five APIs (with migration-count gates) and builds six frontends.

## 3. Conflicts and Risks

| Risk | Severity | Description |
|---|---|---|
| Flyway version collisions | Critical | V1–V10 exist in every product with different SQL; platform-api directory duplicates them flat. Consolidation must namespace versions per schema (e.g., separate `db/migration/common`, `localboost`, `consulting`, `hospitality`, `websiteaudit`, `invoiceassistant` locations with schema-local version sequences). |
| Entity scan overlap | High | `Subscription`/`WebhookEvent` from `fixna-platform-common` (`in.fixna.platform.billing`) are scanned by services whose app package is `in.fixna.platform` (Consulting, Hospitality), forcing duplicate tables. |
| Duplicate security/JWT beans | High | Each API defines its own `SecurityConfig`, `JwtService`, `JwtProperties`, `JwtAuthenticationFilter`, `RequestIdFilter`, rate limiting. Consolidation must register each exactly once and preserve per-product authorization. |
| Package collisions | High | LocalBoost, Consulting, and Hospitality all use `in.fixna.platform.*` with overlapping class names (`User`, `Tenant`, `AuditLog`, etc.). Classpath merging will clash unless packages are namespaced per module. |
| Tenant permission stub | Medium | `TenantContext.hasPermission()` returns `true` in Consulting — known quirk; must not silently widen/narrow access during consolidation. |
| Scheduled job duplication | Medium | Same-named workers in Consulting vs Invoice Assistant vs Website Audit; a single scheduler must run each once with correct tenant context. |
| Duplicate shared tables | Medium | `tenants`, `users`, `refresh_tokens`, `audit_logs`, `subscriptions`, `webhook_events` exist per database. Shared identity is a product decision, not an automatic merge. |
| CORS drift | Low | Per-API `FIXNA_CORS_ALLOWED_ORIGINS` must be merged deliberately so each frontend keeps working. |

## 4. Target Architecture

One deployable Spring Boot application at `backend/platform-api` (Java 21, Spring Boot 3.5.6, single `PlatformApplication`) hosting five product modules under `in.fixna.platform.<product>` namespaces (adapting existing packages rather than blindly merging colliding `in.fixna.platform.*` classes), plus a `common` layer consuming `fixna-platform-common`. One PostgreSQL database (`platform_db`, user `platform_user`) with separate schemas (`platform`, `localboost`, `consulting`, `hospitality`, `websiteaudit`, `invoiceassistant`), explicit `@Table(schema=…)` mappings, `ddl-auto: validate`, and per-schema Flyway locations. One Dockerfile / one `platform-api` Compose service; Redis retained. All existing endpoint paths, methods, auth, RBAC, tenant isolation, and integrations preserved; cross-module access only via service interfaces/events and DTOs (no direct cross-module repository use). See Sections 5–8 of this assessment and the companion deliverables for details.

## 5. Module Isolation Rules

No direct cross-module repository access (LocalBoost ↔ Consulting ↔ Hospitality ↔ Website Audit ↔ Invoice Assistant). Cross-module communication via explicit service interfaces or domain events; shared code only in the common layer; DTOs/contracts across boundaries; no internal entities exposed; no circular dependencies; product configs kept separate; product tests kept with their modules. Spring Modulith may be evaluated after Phase 2 — not added by default.

## 6. Database Consolidation Strategy

`platform_db` / `platform_user` with product schemas. Preserve table/column names, types, constraints, indexes. Inventory (above): LocalBoost V1–V11, Consulting V1–V19, Hospitality V1–V4, Website Audit V1–V5, Invoice Assistant V1–V10. Strategy: never reuse a version number with different SQL in the same Flyway history — namespace by schema location with independent version sequences; generate (do not auto-execute) creation/data-migration scripts and validation queries; no DROP/TRUNCATE of production data. See `DATABASE_CONSOLIDATION_PLAN.md` and `DATABASE_MIGRATION_GUIDE.md`.

## 7. Phased Migration Sequence

| Phase | Content |
|---|---|
| 1 — Discovery (this document) | Inventory builds, entrypoints, packages, security, jobs, Flyway, Docker/CI. No code changes. |
| 2 — Foundation | `platform-api` skeleton: Boot config, datasource, Flyway locations, health, common security (single registration). Build + test. |
| 3 — Shared platform | Reconcile `fixna-platform-common` vs per-API duplicates (JWT, filters, errors, CORS, tenant). No duplicate beans. |
| 4 — LocalBoost | Move controllers/services/repos/entities/DTOs/config; schema mapping; run LocalBoost tests. |
| 5 — Consulting | Same for Consulting incl. embedded website-audit/invoice-assist; run tests. |
| 6 — Hospitality (+ Website Audit / Invoice Assistant standalones) | Migrate if implemented; otherwise boundary only. |
| 7 — Database | Consolidate scripts, resolve collisions, validation SQL, permissions. No destructive production ops without approval. |
| 8 — Docker | Single image/Compose service, Redis retained, healthchecks, graceful shutdown. |
| 9 — Regression | Full test suite, API/security/tenant/Redis/integration validation. |
| 10 — Deployment readiness | Deployment + rollback guides; no auto-deploy; old services removed only after validation. |

## 8. Deliverables and Next Steps

Deliverables: this assessment; `PLATFORM_API_ARCHITECTURE.md`; `DATABASE_CONSOLIDATION_PLAN.md`; `DATABASE_MIGRATION_GUIDE.md`; `PLATFORM_API_DEPLOYMENT_GUIDE.md`; `PLATFORM_API_ROLLBACK_PLAN.md`; `API_COMPATIBILITY_REPORT.md`; `BACKEND_MIGRATION_TEST_REPORT.md`; updated `backend/README.md`; updated `.env.example`; consolidated Dockerfile/Compose/config, migration scripts, validation SQL, boundary tests.

**Next steps:** (1) confirm package-namespacing decision for colliding `in.fixna.platform.*` classes; (2) approve per-schema Flyway namespacing (Section 6); (3) capture the test baseline (historical: LocalBoost 229, Consulting 136 — verify by running suites); (4) proceed to Phase 2 foundation only after approval — no service deletions before validation.