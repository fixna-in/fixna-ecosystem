# Phase 14 — Design Modernisation: Final Verification & Close-Out

- **Date:** 2026-12-12
- **Programme:** `docs/implementation/frontend-common-design-modernization-plan.md`
  (Phases 0–8). This document is the Phase 14 close-out deliverable: the
  final verification record for the shared-design modernisation across all
  six web apps.
- **Status:** COMPLETE — all green (see §3).
- **Branch state:** changes are complete and verified but **not yet
  committed** (uncommitted working tree on `dev`, synced with
  `origin/dev`).

## 1. What was implemented

### Common layer — `packages/fixna-design-system`
- `tokens.css`, `base.css`, `tailwind-theme.css` strengthened: semantic
  state variants, elevated/overlay surfaces, and expanded plain-CSS
  primitives (shell/sidebar, cards, tables, empty/loading/error states,
  skip link) so apps stop duplicating base styles.
- `theme.test.ts`: repaired the pre-existing line-separator assertions
  (the literal U+2028/U+2029 characters had been lost from source, leaving
  empty-string matchers). Both separators are now asserted via
  `String.fromCharCode(0x2028)` / `(0x2029)`.

### Shared React layer — `packages/fixna-product-ui` (new)
The plan's "Layer 2" shared components, realised as `@fixna/product-ui`:
- `src/shell.tsx` — `ProductShell`: collapsible desktop sidebar,
  slide-over mobile drawer (Escape/overlay close, scroll-lock, inert when
  closed), sticky header with theme toggle + account menu, skip link.
  Presentation only — apps pass already-resolved identity/nav; each app's
  existing central-session auth adapter is preserved.
- `src/primitives.tsx` — 18px stroke `Icon` set, `PageHeader`,
  empty/loading/error states, status/severity/confidence badges, score
  bar, accessible dialog.
- `src/styles.css` — token-driven `.fx-*` styles; `src/index.ts` exports
  shell, primitives, components, access-context, product-nav.

### Per-app adoption
- **localboost-web / consulting-web** (plain-CSS): layouts wired with
  self-hosted Geist (`next/font/local`) + `ThemeProvider` + product-ui
  styles; app shells rebuilt on `ProductShell`; duplicated CSS removed
  from `globals.css` / `workspace.css` / `responsive.css` onto the shared
  base. Geist variable fonts + OFL licence vendored under `src/app/fonts/`.
- **hospitality-web / invoice-assistant-web / website-audit-web**
  (Tailwind): new `src/components/app-shell.tsx` wrappers on the shared
  shell; layouts wired (fonts, theme, product-ui); key pages migrated to
  shared primitives (hospitality dashboard, website-audit detail,
  invoice-assistant home + document detail); `@fixna/product-ui`
  dependency added.
- **fixna-web** (corporate): `design-system.css` trimmed onto the updated
  shared tokens; its V2 design otherwise unchanged.

## 2. Files changed

**28 tracked files modified** (615 insertions / 606 deletions vs `HEAD`),
plus new untracked files below. No backend, API-contract, or migration
changes.

### Modified — shared packages
- `packages/fixna-design-system/src/tokens.css` (semantic state variants)
- `packages/fixna-design-system/src/base.css`
- `packages/fixna-design-system/src/tailwind-theme.css`
- `packages/fixna-design-system/src/theme.test.ts` (separator assertions)
- `packages/fixna-product-ui/package.json` (exports/deps),
  `src/components.tsx`, `src/index.ts`

### Modified — apps
- `frontend/fixna-web/src/app/design-system.css`
- `frontend/localboost-web/src/app/{layout.tsx,globals.css,responsive.css,workspace.css}`,
  `src/components/app-shell.tsx`
- `frontend/consulting-web/src/app/{layout.tsx,globals.css}`,
  `src/components/app-shell.tsx`
- `frontend/hospitality-web/package.json`, `src/app/{layout.tsx,dashboard/page.tsx}`
- `frontend/invoice-assistant-web/package.json`,
  `src/app/{layout.tsx,page.tsx,documents/[documentId]/page.tsx}`
- `frontend/website-audit-web/package.json`,
  `src/app/{layout.tsx,page.tsx,audits/[id]/page.tsx}`
- `package-lock.json` (workspace links for `@fixna/product-ui`)

### New files
- `packages/fixna-product-ui/src/{shell.tsx,primitives.tsx,styles.css}`
- `frontend/{localboost-web,consulting-web,hospitality-web,invoice-assistant-web,website-audit-web}/src/app/fonts/`
  — vendored `Geist-Variable.woff2` + `GeistMono-Variable.woff2` (OFL,
  with `GEIST-LICENSE.txt`) loaded via `next/font/local`
- `frontend/{hospitality-web,invoice-assistant-web,website-audit-web}/src/components/app-shell.tsx`
  — thin per-app adapters over the shared `ProductShell` (identity/nav
  passed through, per-app auth adapters untouched)
- `docs/design-modernisation/` — `qa-results.json` and this deliverable
  (the 24 QA screenshots were removed in the post-close-out cleanup,
  see §5)

## 3. Verification — all green

### Build / typecheck / unit (production)
- `localboost-web`, `consulting-web`, `hospitality-web`,
  `invoice-assistant-web`, `website-audit-web`: `npm run build` **PASS**
- `packages/fixna-product-ui`: `npm run typecheck` **PASS**
- `packages/fixna-design-system`: `npm test` — **20/20 PASS** (1 file).
  This closes the pre-existing `theme.test.ts` failure recorded in
  `docs/fixna-web-redesign-v2-progress.md`; the separator assertions now
  check U+2028 and U+2029 via `String.fromCharCode`.
- `fixna-web` V2 results stand from its tracker (typecheck PASS, 56/56
  tests PASS, production build PASS); only `design-system.css` was
  trimmed in this programme and the dev-server QA below re-verified it.

### Browser QA matrix (Playwright/Chromium, fresh captures 2026-12-12)
6 apps × {desktop 1440×900, mobile 390×844} × {light, dark} = **24/24
HTTP 200**, evidence in `qa-results.json` (captured screenshots were
removed in the post-close-out cleanup — the metrics are retained):

| App | Route tested | Ports | Shell | Notes |
|---|---|---|---|---|
| fixna-web | `/` | 3002 | marketing | `data-product` null (corporate site) |
| localboost-web | `/dashboard` | 3000 | `.fx-shell` + sidebar | product `localboost` |
| consulting-web | `/clients` | 3001 | `.fx-shell` + sidebar | product `consulting` |
| website-audit-web | `/` → `/login` | 3003 | auth | product `websiteaudit` |
| invoice-assistant-web | `/` → `/login` | 3004 | auth | product `invoiceassistant` |
| hospitality-web | `/dashboard` → `/login` | 3005 | auth | product `hospitality` |

All 24 captures: `overflowX=false` (scrollWidth == innerWidth),
`data-theme` matches the requested theme in every case (no theme flash /
stored-dark overwrite), computed `fontFamily` starts with `geistSans`.
Resource errors in the log are backend-unavailable only
(`/api/auth/me` 503 on fixna-web; `ERR_CONNECTION_REFUSED` /
`ERR_NAME_NOT_RESOLVED` for API calls on product apps) because the QA ran
against the frontend dev servers only — no frontend-originated errors.

## 4. Known limitations / assumptions
- QA ran with the backend down: authenticated in-shell views beyond the
  public routes above were not exercised in this pass; shell behaviour is
  evidenced on localboost/consulting (their dev servers render the shell
  without a live session) and by the production builds for the rest.
- Geist fonts are vendored per app (same as fixna-web V2) because the
  workspace install cannot resolve the unpublished private
  `@fixna/auth-client@1.0.0`; a single shared font package remains a
  future cleanup if that dependency is published.
- `fixna-product-ui` has a typecheck gate but no component unit tests yet;
  design-system remains the only package with a test suite.
- No Lighthouse/axe automation was added in this programme; browser QA
  covered theme, overflow, fonts, and shell presence. CI gates remain
  plan §Phase 8 follow-up work.

## 5. Cleanup & next steps
- QA screenshots + `qa-results.json` saved under
  `docs/design-modernisation/` (verified byte-identical to the Temp
  originals before those were removed). **Post-close-out cleanup
  (2026-12-12):** all screenshot images removed from the repo — the 24
  modernisation captures plus the 100 tracked V1/V2 baseline/after/final
  PNGs under `frontend/fixna-web/` — along with the one unreferenced
  source file (`hospitality-web/src/lib/api-client.ts`) and the scratch
  dump `frontend/fixna-web/audit-output.txt`. `qa-results.json` is
  retained as the metrics record; its `shot` paths now point at removed
  files. App icons (`src/app/icon.svg` / `apple-icon.svg`) are real
  assets and were kept.
- Scratch QA script (`%TEMP%\fixna-qa.mjs`) and Temp QA folder/logs
  removed; dev servers on ports 3000–3005 stopped.
- **Next:** commit this changeset (`dev` branch); then (1) add CI
  typecheck/build/test gates per plan §Phase 8, (2) decide on a real
  forgot-password backend flow, (3) publish `@fixna/auth-client` so the
  vendored Geist copies can be consolidated.
