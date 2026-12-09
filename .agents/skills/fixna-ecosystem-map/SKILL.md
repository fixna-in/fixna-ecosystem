---
name: fixna-ecosystem-map
description: >-
  End-to-end reference map for the Fixna Ecosystem monorepo (5 Spring Boot APIs,
  6 Next.js apps, fixna-platform-common, shared UI packages, Flyway migrations,
  build/test commands, and known codebase quirks). Load before starting
  cross-product work, onboarding a service, debugging auth/DB/CI issues, or
  working on website-audit, invoice-assistant, hospitality, or fixna-web.
---

# Fixna Ecosystem Reference Map

## Quick Rules
- **Product isolation:** 5 independent products (`localboost`, `consulting`, `website-audit`, `invoice-assistant`, `hospitality`) + corporate site (`fixna-web`). Never merge Flyway migrations or import domain code across products.
- **Maven prerequisite:** Run `npm run bootstrap:maven` (`scripts/bootstrap-maven.cmd` on Windows) before testing or packaging any single API, and after any edit to `backend/libs/fixna-platform-common`.
- **Root npm script caveat:** `npm run build:all` and `npm run test:all-apis` cover `localboost` and `consulting` only. Run per-workspace or per-POM commands for the other services (see `.github/workflows/ci.yml` for the full CI matrix).
- **Port 80 & Dokploy:** All API containers run on internal port `80` behind Traefik (`fixnainfra-postgresadmin-qfasaa:5432`, `<app>_db` / `<app>_user`). Local dev uses native PostgreSQL + `docker-compose.yml` (Redis `6379`, Mailhog `1025`/`8025`).

## Build & Test Commands
- **Shared Java lib:** `mvn -f backend/libs/fixna-platform-common/pom.xml test install`
- **Single API test:** `mvn -f backend/<product>-api/pom.xml test`
- **Web app checks (per-app scripts currently configured):**
  - `website-audit-web`, `invoice-assistant-web`, `fixna-web`: `typecheck`, `test`, `build`
  - `localboost-web`: `test`, `build` (uses `@fixna/design-system` plain CSS)
  - `hospitality-web`: `test`, `build` (no `typecheck` script)
  - `consulting-web`: `build` only (no `vitest` harness)
  - `packages/fixna-design-system`: `npm --prefix packages/fixna-design-system test`

## Detailed References
- Product inventory, ports, DBs, Flyway ranges, health endpoints, and auth storage: [service-matrix.md](./references/service-matrix.md)
- Verified active bugs, config mismatches, and hygiene items to watch out for: [known-quirks.md](./references/known-quirks.md)
