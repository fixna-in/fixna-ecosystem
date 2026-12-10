# Product Authorization Matrix

Server-computed access states (`GET /api/v1/platform/products/{code}/access`).
Priority: `ACTIVE > ACCESS_REQUESTED > INVITATION_PENDING >
ENTITLEMENT_INACTIVE / MEMBERSHIP_INACTIVE > ONBOARDING_REQUIRED >
DISCOVERY_ONLY`. Authenticated-without-access returns **200**, not 401/403.

| State | Meaning | `operationalAccess` | `requiredAction` | Landing UI |
|---|---|---|---|---|
| `ACTIVE` | ACTIVE membership + effective entitlement + role ≥ VIEWER | true | `OPEN_WORKSPACE` | status badge "active"; no banner; AUTHORIZED nav visible |
| `ACCESS_REQUESTED` | latest request SUBMITTED/UNDER_REVIEW | false | `NONE` (pending) | "request submitted" pending state; banner links to status |
| `INVITATION_PENDING` | pending invitation for user email + product | false | `ACCEPT_INVITATION` | invitation CTA |
| `ENTITLEMENT_INACTIVE` | entitlement exists, not effective (expired/suspended) | false | `REQUEST_ACCESS` | access-required banner |
| `MEMBERSHIP_INACTIVE` | membership exists, not ACTIVE | false | `REQUEST_ACCESS` | access-required banner |
| `ONBOARDING_REQUIRED` | member but no product entitlement | false | `CREATE_TENANT` / `REQUEST_ACCESS` | onboarding CTA |
| `DISCOVERY_ONLY` | authenticated, no membership+entitlement+role | false | `REQUEST_ACCESS` | access-required banner |

Unauthenticated: discovery copy still renders (PUBLIC items); banner and
tenant selector render nothing operational; protected entry points redirect
to central login with `returnTo` preserved (existing SSO behaviour).

## Route visibility (frontend nav; server enforces separately)

| Route class | Examples | Visibility |
|---|---|---|
| Overview / Features / How It Works | `/`, `/#features` | PUBLIC |
| Request Assistance | `/request-access` | DISCOVERY |
| Account-scoped | profile menus | AUTHENTICATED |
| Operational workspace | LocalBoost Dashboard/Businesses/Campaigns/Leads; Consulting Clients/Projects/Meetings/Proposals/Invoices/Website/AI; Hospitality Dashboard (placeholder) | AUTHORIZED |

## Invariants

- `permissions[]` contains only centrally granted permissions; the
  frontend never invents roles and never trusts client-supplied ids.
- `eligibleTenants[]` contains only ACTIVE-satisfying tenant memberships
  for this product; another tenant's id → 403 on the server.
- Product access is per-product: ACTIVE on LocalBoost says nothing about
  Consulting (Journey D). Tenant ownership alone grants nothing without
  membership + entitlement + role.
- Registration alone creates no membership/entitlement (Rule 1).
