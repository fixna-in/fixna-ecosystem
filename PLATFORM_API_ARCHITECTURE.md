# Fixna Unified Platform API — Architecture

## 1. Overview

The Fixna Ecosystem backend is consolidated into a single Spring Boot application named **`platform-api`** (`backend/platform-api/`), adopting a **Modular Monolith Architecture**.

This consolidation combines six previously independent backend services (`localboost-api`, `consulting-api`, `hospitality-api`, `website-audit-api`, `invoice-assistant-api`, and `fixna-platform-common`) into one deployable artifact and Docker container while rigorously preserving product-level code boundaries, database isolation, security contracts, and test suites.

---

## 2. Logical Package Structure

```text
in.fixna.platform/
├── PlatformApplication.java          # Single Spring Boot main class
├── common/                           # Shared platform infrastructure
│   ├── config/                       # Flyway schema strategy, security config, CORS
│   ├── observability/                # Shared health/readiness endpoints & metrics
│   ├── tenant/                       # Tenant context & context propagation SPIs
│   └── web/                          # Global exception handler, API error envelopes, rate limiter
├── identity/                         # Shared corporate identity & authentication
├── contact/                          # Corporate contact form module
├── localboost/                       # LocalBoost product module (SMB marketing)
├── consulting/                       # Consulting product module (CRM & proposals)
├── hospitality/                      # Hospitality product module (bookings & stays)
├── websiteaudit/                     # Website Audit product module
└── invoiceassistant/                 # Invoice Assistant product module (OCR & PDF extraction)
```

---

## 3. Module Isolation & Boundaries

Even though all modules run inside the same JVM:
1. **No direct inter-module repository access**: modules communicate via explicit service boundaries or Spring application events.
2. **Independent product schemas**: each module owns its database tables in its designated PostgreSQL schema within `platform_db`.
3. **Product-level security**: authentication is fully central (Option 2, `CENTRAL_AUTH_PROGRESS.md` Chunks 2–8) — there is no module-level auth anywhere. Authorization is resolved per-request by `CentralProductContextFilter` from the central principal: ACTIVE central membership + effective product entitlement + highest role, mapped into each module's vocabulary (fail-closed `403 PRODUCT_ACCESS_REQUIRED`). Module `TenantContext`s carry CENTRAL tenant/user ids (data re-keyed by per-module Flyway migrations; a consulting portal user additionally needs a `ClientPortalMembership`, hinted via `X-Fixna-Client-Id`).

---

## 4. Security Architecture

- **Single Filter Chain**: `SecurityConfig` registers a single stateless `SecurityFilterChain` with CORS, CSRF disabled, request ID tracing, security headers, and rate limiting. Order: central-auth rate limiter → `JwtAuthenticationFilter` (Bearer) → `SessionAuthenticationFilter` (cookie; Bearer wins) → `CookieCsrfFilter` → `CentralProductContextFilter`.
- **Central Authentication (fully central)**: login exists ONLY at `/api/v1/platform/auth/**` (HttpOnly `FIXNA_SESSION` cookie; central Bearer tokens from the same identity). `JwtAuthenticationFilter` validates a Bearer token and sets the plain central userId principal (`ROLE_USER`) — there is no tenant-claim honoring and no module SPI (the `TenantTokenAuthenticator` SPI was retired in Chunk 8). `CentralProductContextFilter` then resolves per-request product scope from the central entitlement (fail-closed).
- **Public Endpoints**: central session-minting identity (`/api/v1/platform/auth/{signup,login,google,platform/login}`), product discovery registry display (`/api/v1/platform/products{,/*}`), product health probes (`/api/v1/health/**`), Actuator health/info, OpenAPI/Swagger documentation, the signature-verified Razorpay webhook (`/api/v1/localboost/billing/webhooks/**`), and consulting's public surface (`/api/v1/consulting/public/**`). No product `/auth/**` path is public — product auth controllers no longer exist (guarded by `PublicEndpointComplianceTest`). Session endpoints (`/me`, `/sessions`, `/logout`) are authenticated, not public. Contact submission (`POST /api/v1/contact`) is also authenticated — only users with an active central session (`FIXNA_SESSION` cookie or central Bearer) may submit an enquiry; the corporate site mirrors this gate in its UI and BFF route.
