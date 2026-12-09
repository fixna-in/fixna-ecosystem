# Fixna Ecosystem — API Compatibility Report

## 1. Executive Summary

The backend consolidation into `platform-api` successfully preserves all existing frontend API contracts, endpoint paths, request/response DTOs, and error envelopes.

---

## 2. Endpoint Mappings & Resolution of Collisions

| Product / Feature | Original Endpoint Path | Consolidated Endpoint Path | Notes |
|---|---|---|---|
| **Corporate Identity** | `/api/v1/auth/login` | `/api/v1/platform/auth/platform/login` (signup: `/api/v1/platform/auth/signup`) | Module-prefixed under `platform` to avoid collisions with per-product auth. |
| **LocalBoost Auth** | `/api/v1/auth/*` | `/api/v1/localboost/auth/*` | Module-prefixed (`register`, `login`, `refresh`, `logout`). |
| **Consulting Auth** | `/api/v1/auth/*` | `/api/v1/consulting/auth/*` | Module-prefixed to avoid collision with other product auth. |
| **Consulting Portal Auth** | `/api/v1/portal/auth/*` | `/api/v1/consulting/portal/auth/login` | Module-prefixed under `consulting`. |
| **LocalBoost Health** | `/api/v1/health` | `/api/v1/localboost/health` (+ `/ready`) | Module health probe; canonical platform probe stays `/api/v1/health` (+ `/ready`). |
| **Consulting Health** | `/api/v1/health` | `/api/v1/consulting/health` (+ `/ready`) | Module health probe. |
| **Hospitality Auth** | `/api/v1/auth/*` | `/api/v1/hospitality/auth/*` | Module-prefixed. |
| **Website Audit** | `/api/v1/auth/*`, `/api/v1/website-audits/*` | `/api/v1/website-audit/auth/*`, `/api/v1/website-audit/website-audits/*` | Module-prefixed; job self-links updated accordingly. |
| **Invoice Assistant** | `/api/v1/auth/*`, `/api/v1/invoice-documents/*` etc. | `/api/v1/invoice-assistant/auth/*`, `/api/v1/invoice-assistant/invoice-documents/*` etc. | Module-prefixed. |
| **All Product APIs** | `/api/v1/*` | `/api/v1/{module}/*` | Every module controller carries its prefix; frontends must set their base URL to `…/api/v1/{module}` (e.g. `NEXT_PUBLIC_API_BASE_URL=https://api.fixna.in/api/v1/consulting`). Shared unprefixed surface: `/api/v1/health/**`, `/api/v1/contact`, `/api/v1/platform/auth/**`. |

---

## 3. Security & Error Response Compatibility

- Error envelopes (`ApiError` with timestamp, status, code, message, path, requestId) are preserved across all modules and global exception handlers.
- JWT token verification and tenant context propagation operate identically to the standalone architecture.
