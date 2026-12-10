# Product Landing Page Standard

Applies to every Fixna product web (LocalBoost, Consulting, Hospitality;
Website Audit / Invoice Assistant fast-follow).

## Required sections (each product's `/`)

1. **Header** — product name/logo, product navigation, Fixna product
   switcher/account controls, tenant selector when the user has >1 eligible
   tenant, sign-in/sign-out per existing app auth.
2. **Hero** — headline, one-paragraph description, primary CTA, secondary
   "explore features" anchor. Copy describes only verified capabilities.
3. **Features** (`id="features"`) — capability cards from the product's
   existing marketing/homepage content. Planned functionality is labelled
   as planned, never presented as available.
4. **How it works** — the product's real onboarding sequence
   (register → create/join tenant → onboarding → use features).
5. **Access status** — `ProductAccessStatusBadge` + access-required banner
   (below). States come from `platform-api` (`accessState`); the frontend
   never invents them.
6. **Access-required message** — shown only when `operationalAccess=false`
   for an authenticated user (see `FIXNA_PRODUCT_ONBOARDING_UX.md` for the
   exact copy and actions). Never shown to users with active access.
7. **Footer** — existing verified Fixna links only; do not invent contact
   details or legal URLs.

## Wiring (shared package)

Every product homepage wraps its landing content in:

```tsx
<ProductAccessProvider apiOrigin={platformApiOrigin(apiBase)} productCode="<CODE>">
  <TenantSelector />
  <ProductAccessStatusBadge />
  <ProductAccessRequiredBanner productTitle="<Product>" requestAccessHref="/request-access" />
  {/* existing hero / features / how-it-works */}
</ProductAccessProvider>
```

- `apiOrigin` is derived with the app's existing `platformApiOrigin()` SSO
  helper from its `NEXT_PUBLIC_API_BASE_URL` — no new env vars.
- If the app's root providers lack `QueryClientProvider`, the landing page
  provides a local one (Hospitality does this) rather than changing app-wide
  provider composition.
- Discovery copy renders for unauthenticated visitors too (fail-closed:
  loading/error ⇒ discovery UI only, no operational nav flash).

## Per-product copy sources

| Product | Landing | Feature source |
|---|---|---|
| LocalBoost | `frontend/localboost-web/src/app/page.tsx` | PLAN/CREATE/MEASURE cards (existing); mock-adapter disclosure retained |
| Consulting | `frontend/consulting-web/src/app/page.tsx` | Workspace links: Clients, Projects, Meetings, Proposals, Invoices, Website, AI |
| Hospitality | `frontend/hospitality-web/src/app/page.tsx` | Bookings/Service/Operations cards labelled **"Planned — not yet generally available"** |

Product directory data (name/tagline/description/statusNote/url/order) is
served by `GET /api/v1/platform/products` from the `platform.products`
registry (V6 columns); long-form landing copy stays in each app.
