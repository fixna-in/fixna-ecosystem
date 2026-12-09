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
3. **Product-level security**: authentication establishes user identity, but authorization is strictly enforced per-module based on tenant membership and product role grants.

---

## 4. Security Architecture

- **Single Filter Chain**: `SecurityConfig` registers a single stateless `SecurityFilterChain` with CORS, CSRF disabled, request ID tracing, security headers, and rate limiting.
- **Unified JWT Authentication**: `JwtAuthenticationFilter` validates incoming Bearer tokens. Token types carrying `tenantId`/`role` claims are authenticated via module-scoped `TenantTokenAuthenticator` SPI implementations, ensuring fail-closed membership checks against each module's repository.
- **Public Endpoints**: Identity signup/login/refresh, contact submission, product health probes (`/api/v1/health/**`), Actuator health/info, and OpenAPI/Swagger documentation.
