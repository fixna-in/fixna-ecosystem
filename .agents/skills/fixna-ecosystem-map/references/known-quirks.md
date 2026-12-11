# Fixna Ecosystem — Verified Active Quirks & Watch-Outs

Use this checklist when debugging auth, persistence, builds, or security in existing services:

## Shared Platform (`fixna-platform-common`)
- **Entity scan coupling:** `Subscription` and `WebhookEvent` live under `in.fixna.platform.billing` with `@Entity`. Any service whose main application package is `in.fixna.platform` (such as `consulting-api` and `hospitality-api`) scans them into Hibernate, requiring `subscriptions` and `webhook_events` tables in Flyway (`consulting-api` `V17`/`V18`, `hospitality-api` `V2`/`V3`).
- **Rate limiting is per-service:** `RateLimiter` and `RateLimitFilter` are copied per API rather than living in `fixna-platform-common`.

## `platform-api` (consolidated monolith)
- **JPA entity-name collisions (fixed 2026-12-10):** Each module ships its own `Tenant`/`User`/`TenantMembership`/`AuditLog`/`AiUsageLog`/`RefreshToken` entities, so `@Entity(name=…)` must be module-prefixed (consulting keeps the canonical name; others e.g. `HospitalityTenant`). Duplicate names crash boot during `EntityManagerFactory` init. Guarded by `EntityNameUniquenessTest` (Hibernate metadata build over all `@Entity` classes under `in.fixna.platform`; no DB needed). Note: prior "fix" commit `7521f0b` only deleted `*.java~` lock files — renames never landed until this fix.
- **No full-context boot test:** `ApplicationContextLoadTest` was excluded during migration, so this class of boot failure shipped undetected. The metadata test above covers the entity-name failure mode only; a Testcontainers `@SpringBootTest` context test (profile `test`) is still recommended.
- **Consulting `TenantMembership` schema (fixed 2026-12-10):** `@Table` now declares `schema = "consulting"` (same for `ClientPortalMembership`). Verified against `platform_db`: Flyway created both tables in the `consulting` schema, so no data move was needed — but the unqualified mapping could never validate via `search_path` (`"$user", public`), which was one of the boot crashes. Do not remove the qualification.
- **Shared billing entities:** `Subscription`/`WebhookEvent` in `fixna-platform-common` are intentionally unqualified (standalone APIs validate them in `public`). In `platform-api` they resolve via `hibernate.default_schema=platform` to `platform.subscriptions`/`platform.webhook_events` (`platform/V3`). Pinning `schema=` in the shared lib would break the standalone APIs. Guarded by `EntitySchemaQualificationTest`.
- **`platform_user` grants (fixed 2026-12-10):** runtime fails with SQLState 42501 (`permission denied for table website_audit_jobs`) if provisioning ran after the first Flyway boot or Flyway connected as a creator other than `fixna_user` — `create-platform-database.sql` grants only existing tables, and `ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user` only matches tables Flyway creates *as* `fixna_user`. Per-schema grant migrations now repair on boot (platform V4, localboost V12, consulting V20, hospitality V5, websiteaudit V6, invoiceassistant V11; no-op when `platform_user` is absent). Immediate repair without redeploy: `tools/platform/sql/repair-platform-grants.sql`; verify with `validate-platform-database.sql`. Guarded by `PlatformUserGrantMigrationTest` (+ `PlatformUserGrantMigrationIT` under Testcontainers). Do not merge these into standalone services — they have no `platform_user` role.

## `localboost` module (`platform-api`)
- **Duplicate `TenantContext` FQCN (historical, standalone era):** the old `backend/localboost-api/.../common/tenant/TenantContext.java` duplicated the class in `fixna-platform-common`; verify the module copy under `backend/platform-api` (`in.fixna.platform.localboost`) before relying on either.
- **Razorpay webhook blocked by auth:** `POST /api/v1/billing/webhooks/razorpay` is not listed in `SecurityConfig` `permitAll()` (nor skipped in `JwtAuthenticationFilter`).
- **Razorpay property prefix mismatch:** `application.yml` defines `fixna.razorpay.*`, whereas `RazorpayPaymentProvider` injects `@Value("${razorpay.key-id:}")` etc.

## `websiteaudit` module (`platform-api`)
- **Missing `jti` in `JwtService`:** Same-second refresh tokens for the same user/tenant/role can produce identical hashes and collide on `refresh_tokens.token_hash`.
- **Stubbed permission check:** `TenantContext.hasPermission(Permission)` returns `true` unconditionally.
- **Crawler bounds vs YAML:** `WebsiteAuditJobWorker` invokes `CrawlBounds.fast()` with hardcoded bounds; only `fixna.website-audit.poll-ms` is wired from YAML.
- **Queued-job concurrency:** `WebsiteAuditJobService.submit` checks for `RUNNING` jobs, not `QUEUED` jobs, before insert; concurrent queued jobs for the same tenant can hit `uq_website_audit_jobs_one_running` when claimed.

## `invoiceassistant` module (`platform-api`)
- **Missing `/api/v1/files/download` endpoint:** `POST /invoice-documents/{documentId}/download-url` generates a URL pointing to `/api/v1/files/download?token=...`, which has no controller handler.
- **Stubbed permission check:** `TenantContext.hasPermission(Permission)` returns `true` unconditionally.
- **Pagination ignored:** `InvoiceDocumentService.list()` loads all tenant rows without `Pageable` and hardcodes total pages to `1`.
- **Upload bypasses rate limit:** `RateLimitFilter` checks `"/api/v1/invoice-documents/"` (trailing slash), missing `POST /api/v1/invoice-documents`.

## `hospitality` module (`platform-api`)
- **Auth & health scaffold only:** No hospitality domain endpoints exist yet (frontend `/dashboard` is a placeholder).
- **JWT claims:** `JwtService` lacks `jti` and uses `"tid"` instead of `"tenantId"`.

## `fixna-web` (corporate site)
- **Auth BFF requires `FIXNA_API_ORIGIN` (runtime env, server-side only):** `/api/auth/*` routes proxy to `${FIXNA_API_ORIGIN}/api/v1/platform/auth/**`. There is deliberately no production default in code — unset in production fails closed with 503 `AUTH_UNAVAILABLE` (server log names the missing variable) instead of silently calling `localhost:8080` (the 2026-12-11 prod login outage: Vercel had no such env var, and no `api.*.fixna.in` DNS record existed for the Dokploy/Render host). Set it in Vercel (project env) or Dokploy runtime env to the deployed platform-api origin; schemeless hosts are repaired with `https://`. Guarded by `frontend/fixna-web/src/app/api/auth/proxy.test.ts`.

## Repository Hygiene & Seeds
- **Seed password hashes:** The `fixnainfo@gmail.com` seed migrations (`consulting-api` `V19`, `localboost-api` `V11`, `website-audit-api` `V5`, `invoice-assistant-api` `V10`, `hospitality-api` `V4`) contain a 61-char placeholder string (`$2a$10$X13s0...`) rather than a valid 60-char BCrypt hash.
- **Leftover files (historical, standalone era):** `services/consulting-api/target/`, `.LCK*.java~` lock files, `backend/invoice-assistant-api/pom-part-marker.txt` — all removed with the standalone APIs; if similar debris reappears under `backend/platform-api`, delete it.
- **Frontend gaps:** `website-audit-web` has no `next.config.*`; `hospitality-web` has `api-client.ts` unused by `auth-context.tsx` and no `typecheck` script; `consulting-web` has no Vitest test harness; `@fixna/brand` is listed in `website-audit-web`, `invoice-assistant-web`, and `hospitality-web` `package.json` but unused in `src/`.
