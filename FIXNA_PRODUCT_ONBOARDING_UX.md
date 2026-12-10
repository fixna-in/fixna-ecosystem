# Product Onboarding UX (Journeys A–F)

## A. Newly registered user
Register/sign in centrally → product directory → open a product → default
landing page renders (discovery copy, no operational nav) →
`ProductAccessRequiredBanner` explains access is required → **Request
Assistance** (`/request-access`) or **Explore Features** (`#features`).

Access-required copy (shared component):

> **Product access required** — "You currently don't have operational
> access to {Product}'s workspaces and features. You can explore product
> capabilities and learn how it helps, or request assistance from our
> team." Buttons: **Request Assistance ↗**, **Explore Features**.

The message never implies the Fixna account is invalid or asks the user to
re-register.

## B. Direct protected URL, authenticated, no access
Central session is detected by `ProductAccessProvider`; the access probe
returns `DISCOVERY_ONLY` (200), so the product landing + banner render
instead of a login/error page. No protected data is fetched or mounted
before the probe resolves (fail-closed while loading). Unauthenticated
visitors follow the existing central login flow with `returnTo` preserved
by the app's existing SSO helpers (server re-validates `returnTo`).

## C. User with product access
Probe returns `ACTIVE` with eligible tenants + permissions → banner
hidden, status badge shows active access, AUTHORIZED nav items appear,
operational routes behave exactly as before (module sessions unchanged).

## D. Access to one product, not another
Authentication is central; product access is evaluated per product code.
LocalBoost `ACTIVE` + Consulting `DISCOVERY_ONLY` renders the Consulting
landing/banner while the LocalBoost workspace stays fully usable.

## E. Multiple tenants
The probe returns all eligible tenants for the product. `TenantSelector`
renders only when >1 exists; switching updates the query key (tenant id),
re-probes access/permissions, and re-renders nav. Tenant-specific query
data is keyed by tenant, so no cross-tenant data leaks.

## F. Requesting access
`/request-access` form → central `POST` (see
`FIXNA_PRODUCT_ACCESS_REQUEST_WORKFLOW.md`) → confirmation with reference
id. The request lands in `platform.product_access_requests` for the
support/admin team; the user can re-check status via the owner-only GET.

## States

`DISCOVERY_ONLY · ONBOARDING_REQUIRED · ACCESS_REQUESTED ·
INVITATION_PENDING · ENTITLEMENT_INACTIVE · MEMBERSHIP_INACTIVE · ACTIVE`
— definitions and required actions in
`FIXNA_PRODUCT_AUTHORIZATION_MATRIX.md`. No internal implementation
details (table names, ids beyond the user's own reference) are exposed.
