# Product Discovery — Test & Security Report

Run date: 2026-12-10. Environment: local Windows workspace (no browser/E2E).

## Backend (JUnit)

Command:
`mvn -f backend/platform-api/pom.xml test -Dtest='in.fixna.platform.identity.**,in.fixna.platform.common.**' -B`

Result: **Tests run: 45, Failures: 0, Errors: 0, Skipped: 1 — BUILD SUCCESS**
(PowerShell reported exit code 1 due to pipeline stderr handling; Maven
itself succeeded.)

Covered by new tests:
- `ProductAccessServiceTest` — every access state (DISCOVERY_ONLY,
  ONBOARDING_REQUIRED, ACCESS_REQUESTED, INVITATION_PENDING,
  ENTITLEMENT_INACTIVE, MEMBERSHIP_INACTIVE, ACTIVE), priority order,
  eligible-tenant computation, cross-tenant rejection.
- `ProductAccessRequestServiceTest` — validation, consent, honeypot,
  duplicate-open-request 409, owner-only read, rate limiting hooks.
- `RateLimiterTest` (fixna-platform-common) — window/limit behaviour.
- Existing identity/session suites still pass (regression).

## Frontend builds (Next.js, includes TypeScript)

| App | Command env | Result |
|---|---|---|
| localboost-web | `NEXT_PUBLIC_API_BASE_URL=https://api.fixna.in/api/v1/localboost` | ✅ (`/request-access` generated) |
| consulting-web | `.../api/v1/consulting` | ✅ (`/request-access` generated) |
| hospitality-web | `.../api/v1/hospitality` | ✅ (`/request-access` generated) |
| website-audit-web | `.../api/v1/website-audit` | ✅ (unchanged) |
| invoice-assistant-web | `.../api/v1/invoice-assistant` | ✅ (unchanged) |
| fixna-web | `NEXT_PUBLIC_SITE_URL=https://www.fixna.in` | ✅ (unchanged) |

Shared packages: `fixna-auth-client` and `fixna-product-ui` typecheck clean.

Fixes made during verification: escaped-quote corruption in
`fixna-auth-client/src/index.ts` (rewritten as native TS); missing closing
`</div>` + orphan tag in `fixna-product-ui/src/components.tsx`; duplicate
`"use client"` dropped in LocalBoost request-access client; zodResolver
cast (`as any`) for the repo's zod v4 + `@hookform/resolvers` v3 mismatch.

## Security checks (code-level)

- Identity for new endpoints derives from session/Bearer only; client
  `tenantId` is re-validated server-side (403 before data).
- Public discovery exposes registry fields only (no emails/user ids).
- Request read is owner-only (404 otherwise); no public status PATCH.
- Rate limiting + honeypot + consent + duplicate guard on submissions;
  audit event logs request id/product only — no message body or tokens.
- `SecurityConfig` permits only the two public GET discovery endpoints;
  POST/GET request endpoints require authentication.
- No cookie/CORS/CSRF changes; global logout untouched (central revoke +
  BroadcastChannel still in each app's auth context).
- Frontend stores no authz decisions in browser storage; provider fails
  closed (discovery UI only) on loading/error.

## Not verified in this increment (explicit limitations)

- **No browser/E2E run** and no live `platform-api` + DB integration run:
  journeys A–F and the direct-URL matrix (§11 of the architecture doc)
  still need a scripted browser pass against a deployed/staging stack.
  Playwright is a dependency in some apps but no harness exists yet.
- **No server-side route-guard change**: operational routes rely on their
  existing module checks/templates (unchanged behaviour). The landing
  banner/selector is UX only — never a security boundary.
- **No central↔module tenant bridge**: central ACTIVE does not mint module
  sessions/tokens (proposal D1/D3). Users may still pass through the
  existing module login from the landing page.
- **Hospitality operations unimplemented**: dashboard is a placeholder;
  all Hospitality capabilities are labelled planned.
- **Website Audit / Invoice Assistant not migrated** (fast-follow).
- Full `npm run test:platform-api` (all modules) not re-run end-to-end in
  this session — identity+common suites were; run the full suite in CI.
- Migration V6 requires a database with the `platform` schema at V5 to
  validate; it was not applied to a live DB here.

## Recommended next steps

1. CI: full `test:platform-api` + all six builds on the committed tree.
2. Staging: apply V6, run journeys A–F + direct-URL matrix in a browser.
3. Add Playwright harness for landing/access-state smoke tests.
4. Fast-follow Website Audit + Invoice Assistant (see migration report).
5. Owner decisions: D1 bridge, D4 admin model for request triage, D5 domains.
