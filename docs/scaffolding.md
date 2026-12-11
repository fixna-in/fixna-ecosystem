# Product scaffolding

## Monorepo layout

```text
fixna-ecosystem/
├── backend/                         # All Java code
│   ├── libs/fixna-platform-common/  # Shared logging, security, web errors
│   └── platform-api/                # Consolidated Spring Boot monolith
│       └── …/{localboost,consulting,hospitality,websiteaudit,invoiceassistant}/
├── frontend/                        # All Next.js apps
│   └── {product}-web/
├── docs/                            # Docs for both
├── scripts/                         # Dev scripts
├── tools/                           # SQL, utilities
└── docker-compose.yml               # Local infra (platform_db + Redis + Mailhog)
```

Products are **modules** of `platform-api` (since 2026-12-10; the standalone
`backend/{product}-api` services were removed). A new product = a new module
package + schema + migration directory + web app — not a new backend service.

## API service (`backend/platform-api`)

```bash
npm run bootstrap:maven   # once — installs fixna-platform-common:1.0.0
mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local
docker build -f backend/platform-api/Dockerfile -t fixna-platform-api .
```

Module APIs are prefixed `/api/v1/{localboost,consulting,hospitality,website-audit,invoice-assistant}/**`.

## Web app (`frontend/{product}-web`)

```bash
npm --prefix frontend/{product}-web run dev
npm run build:{product}
# .env.local: NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1/{module}
```

## Render blueprint (`render-platform-api.yaml`)

```yaml
dockerfilePath: ./backend/platform-api/Dockerfile
dockerContext: .
buildFilter:
  paths:
    - backend/platform-api/**
    - backend/libs/fixna-platform-common/**
    - pom.xml
```

Web: Vercel root directory `frontend/{product}-web`

## Shared Java library

`backend/libs/fixna-platform-common` — CORS, security headers, API error envelope, logging MDC.

Each product registers `TenantScopeProvider` to wire its own tenant context.
