# Product Access Request Workflow (Request Assistance)

## Flow

1. Authenticated user without operational access opens `/request-access`
   on any migrated product (LocalBoost, Consulting, Hospitality).
2. `RequestAssistanceForm` (shared, `@fixna/product-ui`) collects:
   request type (`PRODUCT_ACCESS`, `PRODUCT_ONBOARDING`,
   `PRICING_ENQUIRY`, `TECHNICAL_ASSISTANCE`, `OTHER`), organization name
   (optional), contact name (prefilled from the central profile), phone
   (optional), message, consent checkbox, and a hidden honeypot field.
3. Client validation: RHF + zod (required fields, min lengths). The form
   disables resubmission while pending and preserves input on error.
4. `POST /api/v1/platform/product-access-requests` (cookie or Bearer auth).
   The server derives user/email from the session — client-supplied values
   are never trusted for identity. `tenantId` is optional and, if given,
   must be the caller's own ACTIVE membership (else 403).
5. Server validates product against the `platform.products` registry,
   honeypot, consent and payload; rate-limits per user/IP via the shared
   `RateLimiter`; rejects duplicates (an open SUBMITTED/UNDER_REVIEW
   request for the same user+product → 409 with the existing id); stores
   the row; writes a `PRODUCT_ACCESS_REQUESTED` security-audit event
   (no message body/PII in logs).
6. Response `201 { requestId, status: SUBMITTED, ... }`; the form shows:
   "Your request has been submitted successfully…" (no SLA promised).
7. `GET /api/v1/platform/product-access-requests/{id}` returns the request
   to its owner only (404 for everyone else — no existence leak).
   Status transitions (`SUBMITTED → UNDER_REVIEW → NEEDS_INFORMATION /
   APPROVED / REJECTED → CLOSED`) are performed by authorized operators
   server-side; there is no public PATCH endpoint in v1.

## Storage

`platform.product_access_requests` (Flyway `platform` V6):
`id, user_id FK, product_id FK, tenant_id NULL FK, request_type,
organization_name, contact_name, contact_email, phone, message, consent,
status CHECK(...), assigned_to NULL, created_at, updated_at`.

## API summary

| Endpoint | Auth | Notes |
|---|---|---|
| `GET /api/v1/platform/products` | public | discovery-safe registry fields |
| `GET /api/v1/platform/products/{code}` | public | 404 if unknown/inactive |
| `GET /api/v1/platform/products/{code}/access?tenantId=` | cookie/Bearer | access-state (§4 of architecture doc); authenticated-without-access = 200 |
| `POST /api/v1/platform/product-access-requests` | authenticated | 201 / 400 / 403 / 409 / 429 |
| `GET /api/v1/platform/product-access-requests/{id}` | owner only | 404 otherwise |
