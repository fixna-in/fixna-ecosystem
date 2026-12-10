# Hospitality

**Status: ✅ LIVE — https://hospitality.fixna.in**

Configurable technology platform for hotel and hospitality operations. Web deploys independently; the API is a module of the shared `platform-api` backend.

## Boundaries

- API module: `backend/platform-api` (`in.fixna.platform.hospitality`, prefix `/api/v1/hospitality`, schema `hospitality`, Flyway V1–V5)
- Web: `frontend/hospitality-web` (Next.js 16 / React 19 / TypeScript), dev port **3002**
- Deployment: shared `render-platform-api.yaml` (backend) + Vercel (web) — see [`docs/deployment/hospitality.md`](../deployment/hospitality.md)

Do **not** share migrations with Consulting, LocalBoost, Website Audit, or Invoice Assistant products — each module keeps its own schema directory.

## What is implemented (MVP)

- JWT auth (register / login / refresh), `/me`, tenant + membership isolation, RBAC.
- Operations management, guest experiences, service workflows, business configuration.

## Frontend routes

- `/` — dashboard
- `/login` — sign in / create a workspace
- Operations, guest management, service workflows, configuration

See `docs/specs/` for deeper product/API/DB/threat‑model specs when available.
