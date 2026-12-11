# Fixna Ecosystem

Multi-product monorepo: **one consolidated backend** (`backend/platform-api`,
a modular monolith) hosting every product as a module, plus independently
deployed Next.js web apps. Since 2026-12-10 the five standalone APIs were
removed; isolation is by module package + PostgreSQL schema.

```text
                          FIXNA ECOSYSTEM
                                |
        +-------+--------+--------+--------+--------+
        |       |        |        |        |        |
   LocalBoost  Consulting  Website Audit  Invoice Assistant  Hospitality
   Web         Web         Web            Web                Web
        \________|_________|_____________|________________/
                 |
        backend/platform-api  (single Spring Boot app, port 80)
        modules: localboost · consulting · websiteaudit ·
                 invoiceassistant · hospitality · identity · contact
                 |
        platform_db schemas: platform · localboost · consulting ·
                 hospitality · websiteaudit · invoiceassistant
                 |
        backend/libs/fixna-platform-common (shared Java library)
```

## Principles

| Principle | Implementation |
|-----------|----------------|
| Modular monolith backend | One Spring Boot app (`platform-api`); one module per product under `in.fixna.platform.{module}` |
| No product coupling | Modules never import each other's domain code/repos; cross-module via services/events |
| Shared infra only | `fixna-platform-common` holds web/security/logging primitives — not business domains |
| Schema isolation | One `platform_db`, one schema + Flyway history per module |
| Independent web deploys | Each `frontend/{product}-web` deploys separately against its module prefix `/api/v1/{module}` |

## Repository layout

See [../scaffolding.md](../scaffolding.md) and root [README.md](../../README.md).

## Related docs

- [Product boundaries](./product-boundaries.md)
- [Shared platform library](./shared-platform.md)
- [Database isolation](./database-isolation.md)
- [Deployment](./deployment.md)
