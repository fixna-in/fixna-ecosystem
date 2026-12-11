# Fixna OpenAPI Validation Report

> **Status:** Phase A/B baseline (against the **attached stale snapshot**).
> The automated validator itself is a Phase D deliverable — see §3 for the
> exact gate list it must implement. Regenerated-spec validation supersedes
> this report in Phase D/F.

## 1. Baseline: attached `api-docs.json` vs code (verified, audit §4)

Snapshot: `C:\Users\Dell\Downloads\api-docs.json`, 111,210 bytes,
2026-12-10 18:04 IST — generated **before** central-identity commits
`3097f2f` (18:56) and `983abb1` (19:47).

| Check | Result |
|---|---|
| Operations in spec / in code | 185 / 203 |
| Code-only operations (absent by path) | **18 — all central Platform** (`/platform/auth/{login,google,me,logout,logout-all,sessions,sessions/revoke}`, `/legacy/signup`, `/tenants`, `/invitations{,/accept}`, `/entitlements`, `/access`, `/products{,/{code},/{code}/access}`, `/product-access-requests{,/{id}}`) |
| Present-by-path, wrong contract | 1 — `POST /platform/auth/signup` (spec: legacy Bearer; code: cookie-session) |
| Spec-only operations (phantom docs) | **0** |
| Duplicate (method,path) pairs in code | 0 |
| Duplicate tag declarations | 2 — `campaigns` ×2, `ai` ×2 (32 declared, 30 unique) |
| Tags used but undeclared | 6 auto-generated (`Authentication`, `auth-controller`, `contact-controller`, `me-controller`, `health-controller`, `readiness-controller`); 36 tags used in total |
| Duplicate operationIds | 0 (springdoc suffixes) |
| Generic operationIds | 81 strict-pattern (90 loose) of 185; **0 explicit `operationId`s in code** |
| Missing summaries | 5 operations; mojibake summaries: 5 |
| Response documentation | `200` only ×185 (code also returns 201/202/204/400/401/403/404/409/429/500) |
| Security schemes / requirements | **none** (code has cookie + Bearer + webhook signature) |
| Info / servers | title `Fixna LocalBoost API`; single `http://platform-api.fixna.in` (matches no documented deployment) |

Root cause: generation is annotation-driven (springdoc 2.8.13) from one
`OpenApiConfig` bean carrying the legacy LocalBoost title, no servers/security/
tag metadata; 9 controllers have no `@Tag`; no handler sets `operationId`;
encoding mojibake is **in the Java sources** (double/triple-encoded em-dashes),
so JSON patching cannot fix it.

## 2. What "valid" means after Phase D (acceptance checks)

- 0 duplicate tags; every op has exactly the product-prefixed tag(s) from
  `FIXNA_API_PRODUCT_GROUPING.md`; no declared-but-unused tags.
- 0 duplicate operationIds; every opId explicit and descriptive.
- Every op: summary + description; responses reflect code (incl. `ApiError`
  refs, 201/202/204 where returned); content types real (multipart, CSV/PDF/HTML).
- `securitySchemes` = `sessionCookie` + `bearerAuth` + `razorpaySignature`;
  public ops `security: []`; webhook signed-only.
- All `$ref`s resolve; schemas match DTOs (121 today, regenerated).
- `servers`: HTTPS prod via env; title `Fixna Platform API`; UTF-8 clean.
- Code↔spec diff = 0 (203 ops at HEAD; fewer after W2/W3 removals, by design).

## 3. Validator specification (Phase D implementation)

Add a build/CI step (script over the generated `/v3/api-docs` JSON, runnable
without a booted DB where possible — e.g. a `@SpringBootTest` slice or an
annotation-scan test akin to `EntityNameUniquenessTest`) that **fails** on:

1. Duplicate tag names · declared-but-unused tags · operations with no tag ·
   tags not matching the approved taxonomy.
2. Duplicate or missing `operationId`s; generic-pattern IDs.
3. Missing `summary`/`description`; mojibake markers (`Ã`, `â€`, `ƒÂ`).
4. Unresolved `$ref`s; operations documenting only `200` where the handler
   returns other statuses (spot-checked list).
5. Missing security scheme on protected operations; public ops missing
   `security: []`; webhook op carrying a user-session scheme.
6. Products prefix mismatches (path prefix vs tag product).

Wire into `npm run test:platform-api` (or a `validate:openapi` script +
CI job). Spec JSON is **generated output** — never hand-edited; the attached
snapshot stays in Downloads as audit evidence only.

## 4. Phase F re-validation

Re-run §1's table against the regenerated spec + full backend/frontend
suites; this report is then updated with pass/fail per check and the
migration/rollback outcome (brief §17 Phase F).
