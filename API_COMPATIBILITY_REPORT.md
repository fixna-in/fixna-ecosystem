# Fixna Ecosystem — API Compatibility Report

## 1. Executive Summary

The backend consolidation into `platform-api` successfully preserves all existing frontend API contracts, endpoint paths, request/response DTOs, and error envelopes.

> **Auth update (2026-12-11, `CENTRAL_AUTH_PROGRESS.md` Chunks 2–8):** product-level auth is deleted entirely. All five product webs now log in ONLY centrally (`/api/v1/platform/auth/**`, HttpOnly `FIXNA_SESSION` cookie via `@fixna/auth-client`). The formerly module-prefixed auth endpoints below (`/{module}/auth/*`, incl. the consulting portal credential flow) **no longer exist** — callers get 404. Per-module `/me` endpoints survive with unchanged shapes but resolve identity from the central session. Tenant ids in module payloads are now CENTRAL ids (data re-keyed by per-module Flyway migrations V6/V7/V12/V13/V21/V22). This section supersedes the auth rows of §2; non-auth endpoint mappings are unchanged.

---

## 2. Endpoint Mappings & Resolution of Collisions

| Product / Feature | Original Endpoint Path | Consolidated Endpoint Path | Notes |
|---|---|---|---|
| **Corporate Identity** | `/api/v1/auth/login` | `/api/v1/platform/auth/platform/login` (signup: `/api/v1/platform/auth/signup`) | Module-prefixed under `platform` to avoid collisions with per-product auth. |
| **LocalBoost Auth** | `/api/v1/auth/*` | `/api/v1/localboost/auth/*` → **DELETED (Chunk 5)** | Central-only: `/api/v1/platform/auth/**` + `FIXNA_SESSION`. `/api/v1/localboost/auth/me` kept (central identity, shape unchanged). |
| **Consulting Auth** | `/api/v1/auth/*` | `/api/v1/consulting/auth/*` → **DELETED (Chunk 6)** | Central-only; `/api/v1/consulting/auth/me` kept (central identity). |
| **Consulting Portal Auth** | `/api/v1/portal/auth/*` | `/api/v1/consulting/portal/auth/*` → **DELETED (Chunk 7)** | Cookie-only portal: central session + `X-Fixna-Client-Id` hint; scope = `ClientPortalMembership`. `/consulting/portal/me` kept. |
| **LocalBoost Health** | `/api/v1/health` | `/api/v1/localboost/health` (+ `/ready`) | Module health probe; canonical platform probe stays `/api/v1/health` (+ `/ready`). |
| **Consulting Health** | `/api/v1/health` | `/api/v1/consulting/health` (+ `/ready`) | Module health probe. |
| **Hospitality Auth** | `/api/v1/auth/*` | `/api/v1/hospitality/auth/*` → **DELETED (Chunk 2)** | Central-only; `/api/v1/hospitality/auth/me` kept (central identity). |
| **Website Audit** | `/api/v1/auth/*`, `/api/v1/website-audits/*` | `/api/v1/website-audit/auth/*` → **DELETED (Chunk 3)**; `/api/v1/website-audit/website-audits/*` unchanged | Central-only; job self-links unchanged. |
| **Invoice Assistant** | `/api/v1/auth/*`, `/api/v1/invoice-documents/*` etc. | `/api/v1/invoice-assistant/auth/*` → **DELETED (Chunk 4)**; `/api/v1/invoice-assistant/invoice-documents/*` etc. unchanged | Central-only. |
| **All Product APIs** | `/api/v1/*` | `/api/v1/{module}/*` | Every module controller carries its prefix; frontends must set their base URL to `…/api/v1/{module}` (e.g. `NEXT_PUBLIC_API_BASE_URL=https://api.fixna.in/api/v1/consulting`). Shared unprefixed surface: `/api/v1/health/**`, `/api/v1/contact`, `/api/v1/platform/auth/**`. |

---

## 3. Security & Error Response Compatibility

- Error envelopes (`ApiError` with timestamp, status, code, message, path, requestId) are preserved across all modules and global exception handlers.
- **Auth compatibility break (intentional, Chunks 2–7):** module Bearer tokens, module refresh tokens, and `/{module}/auth/{login,register,refresh,logout}` endpoints are gone. Clients must authenticate centrally and rely on the `FIXNA_SESSION` cookie (or a central Bearer). Existing module bearer tokens now simply fail JWT validation (no principal → 401 via the entry point), never a legacy tenant grant.
- Tenant context propagation: module `TenantContext`s now carry CENTRAL tenant/user ids resolved per-request by `CentralProductContextFilter` from the central entitlement (fail-closed `403 PRODUCT_ACCESS_REQUIRED`), instead of claims on module tokens. The optional `X-Fixna-Tenant-Id` header is a re-validated hint only.
- The `TenantTokenAuthenticator` SPI and the generic tenant-claims JWT path were retired in Chunk 8; every valid Bearer is a central token (plain userId principal).
