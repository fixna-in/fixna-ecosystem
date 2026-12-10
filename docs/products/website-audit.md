# Website Audit — Product Overview

Standalone SaaS product within the Fixna ecosystem. Identifies technical and
on‑page website issues, shows evidence, and provides a prioritized remediation
plan. Web deploys independently; the API is a module of the shared `platform-api` backend.

## Status: ✅ LIVE — https://websiteaudit.fixna.in

## Boundaries

- API module: `backend/platform-api` (`in.fixna.platform.websiteaudit`, prefix `/api/v1/website-audit`, schema `websiteaudit`, Flyway V1–V6)
- Web: `frontend/website-audit-web` (Next.js 16 / React 19 / TypeScript), dev port **3003**
- Deployment: shared `render-platform-api.yaml` (backend) + Vercel (web) — see [`docs/deployment/website-audit.md`](../deployment/website-audit.md)

Do **not** share migrations with Consulting, LocalBoost, or the
Invoice Assistant product — each module keeps its own schema directory.

## What is implemented (MVP)

- JWT auth (register / login / refresh), `/me`, tenant + membership isolation, RBAC.
- Bounded crawl with SSRF + DNS‑rebinding defenses (ADR‑009/010): http/https only,
  ports 80/443, resolve‑once pinned connect, no redirects, 512 KB body cap.
- Deterministic checks with severity, score, evidence and fix hints.
- Async audit jobs (202 submit + poll + cancel) with bounded worker.
- Self‑contained HTML report (CSP `default-src 'none'`).
- Advisory‑only AI fixes (`POST /website-audits/{id}/fixes`) — never authoritative.
- Auth‑surface rate limiting; health probes at `/api/v1/health` and `/ready`.

## Frontend routes

- `/` — dashboard: submit an audit job, poll progress, list recent audits.
- `/login` — sign in / create a workspace.
- `/audits/[id]` — findings, overall score, report download, AI fix suggestions.

## Not implemented (by design)

- Public marketing/pricing page, `/features`, `/signup` (auth is combined into `/login`).
- Continuous monitoring, automatic fixes, JS rendering/screenshots.
- Subscription/usage billing endpoints.

See `docs/specs/website-audit-*` for the deeper product/API/DB/threat‑model specs.
