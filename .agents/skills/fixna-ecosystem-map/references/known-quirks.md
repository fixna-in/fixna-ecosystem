# Fixna Ecosystem — Verified Active Quirks & Watch-Outs

Use this checklist when debugging auth, persistence, builds, or security in existing services:

## Shared Platform (`fixna-platform-common`)
- **Entity scan coupling:** `Subscription` and `WebhookEvent` live under `in.fixna.platform.billing` with `@Entity`. Any service whose main application package is `in.fixna.platform` (such as `consulting-api` and `hospitality-api`) scans them into Hibernate, requiring `subscriptions` and `webhook_events` tables in Flyway (`consulting-api` `V17`/`V18`, `hospitality-api` `V2`/`V3`).
- **Rate limiting is per-service:** `RateLimiter` and `RateLimitFilter` are copied per API rather than living in `fixna-platform-common`.

## `localboost-api`
- **Duplicate `TenantContext` FQCN:** `backend/localboost-api/src/main/java/in/fixna/platform/common/tenant/TenantContext.java` duplicates the class in `fixna-platform-common`.
- **Razorpay webhook blocked by auth:** `POST /api/v1/billing/webhooks/razorpay` is not listed in `SecurityConfig` `permitAll()` (nor skipped in `JwtAuthenticationFilter`).
- **Razorpay property prefix mismatch:** `application.yml` defines `fixna.razorpay.*`, whereas `RazorpayPaymentProvider` injects `@Value("${razorpay.key-id:}")` etc.

## `website-audit-api`
- **Missing `jti` in `JwtService`:** Same-second refresh tokens for the same user/tenant/role can produce identical hashes and collide on `refresh_tokens.token_hash`.
- **Stubbed permission check:** `TenantContext.hasPermission(Permission)` returns `true` unconditionally.
- **Crawler bounds vs YAML:** `WebsiteAuditJobWorker` invokes `CrawlBounds.fast()` with hardcoded bounds; only `fixna.website-audit.poll-ms` is wired from YAML.
- **Queued-job concurrency:** `WebsiteAuditJobService.submit` checks for `RUNNING` jobs, not `QUEUED` jobs, before insert; concurrent queued jobs for the same tenant can hit `uq_website_audit_jobs_one_running` when claimed.

## `invoice-assistant-api`
- **Missing `/api/v1/files/download` endpoint:** `POST /invoice-documents/{documentId}/download-url` generates a URL pointing to `/api/v1/files/download?token=...`, which has no controller handler.
- **Stubbed permission check:** `TenantContext.hasPermission(Permission)` returns `true` unconditionally.
- **Pagination ignored:** `InvoiceDocumentService.list()` loads all tenant rows without `Pageable` and hardcodes total pages to `1`.
- **Upload bypasses rate limit:** `RateLimitFilter` checks `"/api/v1/invoice-documents/"` (trailing slash), missing `POST /api/v1/invoice-documents`.

## `hospitality-api`
- **Auth & health scaffold only:** No hospitality domain endpoints exist yet (frontend `/dashboard` is a placeholder).
- **JWT claims:** `JwtService` lacks `jti` and uses `"tid"` instead of `"tenantId"`.

## Repository Hygiene & Seeds
- **Seed password hashes:** The `fixnainfo@gmail.com` seed migrations (`consulting-api` `V19`, `localboost-api` `V11`, `website-audit-api` `V5`, `invoice-assistant-api` `V10`, `hospitality-api` `V4`) contain a 61-char placeholder string (`$2a$10$X13s0...`) rather than a valid 60-char BCrypt hash.
- **Leftover files:** `services/consulting-api/target/` (empty compiled dirs), `.LCK*.java~` lock files in `consulting-api`, and `backend/invoice-assistant-api/pom-part-marker.txt`.
- **Frontend gaps:** `website-audit-web` has no `next.config.*`; `hospitality-web` has `api-client.ts` unused by `auth-context.tsx` and no `typecheck` script; `consulting-web` has no Vitest test harness; `@fixna/brand` is listed in `website-audit-web`, `invoice-assistant-web`, and `hospitality-web` `package.json` but unused in `src/`.
