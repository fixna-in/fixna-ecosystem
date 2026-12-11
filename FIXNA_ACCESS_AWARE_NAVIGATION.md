# Access-Aware Navigation

Navigation is data, not hard-coded role checks. Each product declares its
items in `src/product/navigation.ts` using `ProductNavigationItem` from
`@fixna/product-ui`:

```ts
interface ProductNavigationItem {
  id: string; label: string; href: string; product: string;
  visibility: "PUBLIC" | "DISCOVERY" | "AUTHENTICATED" | "AUTHORIZED";
  requiredPermissions?: string[];
  order?: number; children?: ProductNavigationItem[];
}
```

`filterNavigation(items, ctx)` (pure, in `packages/fixna-product-ui/src/product-nav.ts`)
decides visibility from server-provided context:

| Visibility | Shown when |
|---|---|
| `PUBLIC` | anyone (including unauthenticated) |
| `DISCOVERY` | anyone — every authenticated user gets general product discovery |
| `AUTHENTICATED` | central `me()` succeeds |
| `AUTHORIZED` | central product access is ACTIVE for the selected tenant (`operationalAccess`), and `requiresModuleSession` (if set) also has a module session |

## Rules

- **Hidden nav is not authorization.** Every operational page/API still
  enforces its existing server-side checks in `platform-api` module APIs.
  This workstream changed no module auth behaviour.
- Context comes only from `platform-api` (`GET /auth/me` +
  `GET /products/{code}/access`). Nothing authz-related is read from or
  written to browser storage; the provider keeps no persisted cache
  (short React Query `staleTime`, `retry: false`, fail-closed on error).
- Tenant switching re-probes access (query key includes tenant) and the
  selector only renders when >1 eligible tenant exists.
- Revocation takes effect on the next probe/refetch without re-login;
  until then the server still rejects the underlying API calls.

## Current per-product sets

- **LocalBoost** (`frontend/localboost-web/src/product/navigation.ts`):
  PUBLIC Overview/Features/How It Works; DISCOVERY Request Access;
  AUTHORIZED Dashboard, Businesses, Campaigns, Leads.
- **Consulting**: same discovery pattern; operational items mirror the
  existing workspace links (Clients, Projects, Meetings, Proposals,
  Invoices, Website, AI).
- **Hospitality**: PUBLIC Overview/Features; DISCOVERY Request Access;
  AUTHORIZED Dashboard (placeholder route only — modules are planned).

See `FIXNA_PRODUCT_AUTHORIZATION_MATRIX.md` for the route × state matrix.
