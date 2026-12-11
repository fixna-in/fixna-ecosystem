# Fixna API Error Response Standard (Phase B Proposal)

> **Status:** PROPOSED — documents the **existing** contract (verified);
> Phase D references it from every operation. Do not overwrite it with the
> brief's suggested shape.

## 1. Existing envelope (do not reinvent)

`backend/libs/fixna-platform-common/.../web/ApiError.java` (verified):

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 403,
  "code": "FORBIDDEN",
  "message": "Permission denied: CLIENT_MANAGE",
  "path": "/api/v1/consulting/clients",
  "requestId": "correlation-id"
}
```

Produced by `GlobalExceptionHandler` (`@RestControllerAdvice`):
`FixnaException` → carried status + code; bean validation →
`400 VALIDATION_FAILED` with `field: message` joins; unknown exceptions →
generic `500 INTERNAL_ERROR`. **No `details[]`, no `traceId`** — `requestId`
is the correlation id. Query strings are stripped from `path` (may carry
secrets); stack traces and exception messages never reach callers on 500s.
The brief's suggested `{code,message,timestamp,traceId,details[]}` shape is
**not** adopted — `requestId` already serves the traceId role and clients
parse the existing fields.

## 2. Codes in use (per-module strings, carried per-throw)

Examples verified: `INVALID_CREDENTIALS` (401), `EMAIL_TAKEN` (409),
`NO_MEMBERSHIP` / `NO_PORTAL_MEMBERSHIP` (403), `FORBIDDEN` (403),
`VALIDATION_FAILED` (400), `SESSION_ID_REQUIRED` / `SESSION_ID_INVALID`
(400), `SESSION_NOT_FOUND` (404), `EMAIL_ALREADY_REGISTERED` (409),
`TENANT_ID_REQUIRED` / `TENANT_ID_INVALID` (400), `RATE_LIMIT_EXCEEDED` (429),
`INTERNAL_ERROR` (500), `UNAUTHORIZED` (401). Phase D documents per-operation
realistic codes only — **`422` appears unused; do not document it.**

## 3. Status codes actually returned (attach per-operation in Phase D)

200 reads · 201 creates/uploads/tenant/invitation/access-request ·
202 async jobs + honeypot-accept · 204 logout/delete/session-revoke ·
400 validation · 401 bad credentials/refresh · 403 no-membership/revoked ·
404 cross-tenant/absent · 409 email-taken/state conflicts · 429 rate limit ·
500 unexpected/webhook-processing failure. The attached spec documents
`200` only for all 185 operations — Phase D aligns docs to code per endpoint
(no blanket rewrite; `DELETE` returns 204 in several controllers).

## 4. Known deviations to normalise carefully (Phase D inventory)

Legacy central login/signup failures return ad-hoc `AuthResponse{success:false,
message}` bodies (401/400) instead of `ApiError` — `fixna-web` BFF may depend
on the shape; normalise only with a consumer audit. Razorpay webhook returns
empty bodies (400 bad signature/missing event id, 500 processing failure,
200 duplicate/success) — correct for a provider webhook; document as-is.
