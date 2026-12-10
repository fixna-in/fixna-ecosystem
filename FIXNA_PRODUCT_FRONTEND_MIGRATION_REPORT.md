# Product Frontend Migration Report

## Scope delivered

| Product | Landing (`/`) | `/request-access` | Nav config | Status |
|---|---|---|---|---|
| LocalBoost | ✅ provider + tenant selector + badge/banner; existing hero/cards preserved (mock-adapter disclosure kept) | ✅ | `src/product/navigation.ts` | Built |
| Consulting | ✅ provider + tenant selector + banner; hero/workspace links preserved | ✅ | discovery pattern (homepage-driven) | Built |
| Hospitality | ✅ provider + tenant selector/badge/banner + **"Planned — not yet generally available"** badge; features anchor added | ✅ | `src/product/navigation.ts` | Built |
| Website Audit | — | — | — | **Not migrated** (fast-follow) |
| Invoice Assistant | — | — | — | **Not migrated** (fast-follow) |
| fixna-web (corporate) | unchanged (product directory already exists) | — | — | Verified building |

## Shared package — `packages/fixna-product-ui`

Source-exported workspace package (`transpilePackages` added in each
migrated app; `"@fixna/product-ui": "1.0.0"` dependency + `npm install`):

- `src/product-nav.ts` — `ProductNavigationItem`, `filterNavigation`
- `src/access-context.tsx` — `ProductAccessProvider` (central `me()` +
  product access via React Query; `staleTime` 15–30s, `retry:false`,
  fail-closed; no browser-storage authz)
- `src/components.tsx` — `TenantSelector` (>1 eligible tenant only),
  `ProductAccessStatusBadge`, `ProductAccessRequiredBanner`,
  `RequestAssistanceForm` (RHF + zod, honeypot, preserved input on error)

`@fixna/auth-client` gained `listProducts()`, `productAccess(code, tenantId?)`
and `submitAccessRequest(...)`. Existing `access()` probe untouched.

## Hospitality-specific note

Hospitality's root `Providers` has no `QueryClientProvider`, which
`ProductAccessProvider` requires. The homepage and `/request-access`
therefore provide a local `QueryClientProvider` instead of changing
app-wide provider composition. Its operational `/dashboard` remains a
placeholder labelled "Coming soon"; no features were fabricated.

## Website Audit / Invoice Assistant (fast-follow checklist)

Both apps' `/` is currently a module dashboard. Migration = same recipe:
add `@fixna/product-ui` dep + `transpilePackages`, wrap `/` (or an entry
resolver) in `ProductAccessProvider` with their product code, add
`TenantSelector`/banner/badge, add `/request-access` (client+page pair as
in Hospitality), declare `src/product/navigation.ts`. Backend registry
rows already exist via V6 discovery columns; no new API work needed.

## Rollback

- Frontend: revert the product's changes (or per-file) — landing copy and
  existing routes are additive; no operational route was moved/renamed.
- Backend: V6 migration and endpoints are additive and harmless if unused;
  reverting code while keeping the DB is safe. No destructive migrations.
- `package-lock.json` churn is limited to the new workspace package link.
