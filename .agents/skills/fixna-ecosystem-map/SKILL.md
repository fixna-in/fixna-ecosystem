---
name: fixna-ecosystem-map
description: >-
  End-to-end reference map for the Fixna Ecosystem monorepo (one consolidated `platform-api` (5 product modules),
  6 Next.js apps, fixna-platform-common, shared UI packages, Flyway migrations,
  build/test commands, and known codebase quirks). Load before starting
  cross-product work, onboarding a service, debugging auth/DB/CI issues, or
  working on website-audit, invoice-assistant, hospitality, or fixna-web.
---

# Fixna Ecosystem Reference Map

## Quick Rules
- **Product isolation:** 5 product modules (`localboost`, `consulting`, `website-audit`, `invoice-assistant`, `hospitality`) inside the single `backend/platform-api` + corporate site (`fixna-web`). Never merge Flyway migrations across schema directories or import domain code across modules.
- **Maven prerequisite:** Run `npm run bootstrap:maven` (`scripts/bootstrap-maven.cmd` on Windows) before testing or packaging `platform-api`, and after any edit to `backend/libs/fixna-platform-common`.
- **Root npm script caveat:** `npm run build:all` covers `localboost` and `consulting` only. Run per-workspace build scripts for the other apps (see `.github/workflows/ci.yml` for the full CI matrix). Backend tests: `npm run test:platform-api`.
- **Port 80 & Dokploy:** The single `platform-api` container runs on internal port `80` behind Traefik (`api.platform.fixna.in` → one `platform_db`, schema per module). Local dev uses `docker compose` (Postgres `5432`, Redis `6379`, Mailhog `1025`/`8025`; API published on `127.0.0.1:8080`).

## Build & Test Commands
- **Shared Java lib:** `mvn -f backend/libs/fixna-platform-common/pom.xml test install`
- **Backend test:** `mvn -f backend/platform-api/pom.xml test` (module tests under `in.fixna.platform.<module>`)
- **Web app checks (per-app scripts currently configured):**
  - `website-audit-web`, `invoice-assistant-web`, `fixna-web`: `typecheck`, `test`, `build`
  - `localboost-web`: `test`, `build` (uses `@fixna/design-system` plain CSS)
  - `hospitality-web`: `test`, `build` (no `typecheck` script)
  - `consulting-web`: `build` only (no `vitest` harness)
  - `packages/fixna-design-system`: `npm --prefix packages/fixna-design-system test`

## Detailed References
- Module inventory, prefixes, schemas, Flyway ranges, health endpoints, and auth storage: [service-matrix.md](./references/service-matrix.md)
- Verified active bugs, config mismatches, and hygiene items to watch out for: [known-quirks.md](./references/known-quirks.md)
