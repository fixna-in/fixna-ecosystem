# FIXNA Corporate Site — Premium Redesign V2 — Progress Tracker

> **How to resume in a new task:** Read this file top-to-bottom, then
> `git status` + `git log --oneline -3`. Continue at the first unchecked
> item under "Checklist". Update this file (check the box, append to the
> change/verification logs) after **every** completed step. Do not redo
> completed steps. Scope is frozen unless the user says otherwise.
> V1 tracker (superseded direction, still useful history):
> `docs/fixna-web-redesign-progress.md`.

## Task & frozen decisions (V2)
- **Objective:** Meaningful visual transformation of `frontend/fixna-web` —
  premium enterprise technology/product-engineering presence (Linear/Stripe/
  Vercel/Raycast-grade craft, original identity). Not minor CSS tweaks.
- **Skill:** Anthropic `frontend-design` invoked via the `skills` tool (the
  brief's `.claude/skills/frontend-design/SKILL.md` does not exist in this
  repo). UI UX Pro Max / Vercel Web Design Guidelines / React Best
  Practices skills are NOT installed — not pretended; their principles
  (hierarchy, accessibility, performance) are applied manually.
- **Scope:** `frontend/fixna-web` ONLY. Shared `@fixna/design-system`
  package unchanged (fixna-web-local token/font overrides only, documented).
  No backend/API contract changes.
- **Preserve (hard):** all routes & metadata/canonical, Google OAuth,
  `/api/auth/**`, `returnTo` handling (client + server re-validation),
  contact gate + honeypot + `/api/contact`, theme persistence
  (`fixna.theme`), honest product-status notes, real product names/status.
  No invented stats/testimonials/features. No new dependencies except the
  Geist font package (justified: brief's preferred font; self-hosted via
  `next/font`, no runtime CDN).
- **Forgot password:** NO such flow exists in this repo (no route, no API).
  Brief asks for it in the design, but adding one needs a backend contract.
  Decision: add password-visibility toggle only; do NOT invent a dead
  "forgot password" link. Flagged for a future backend task.

## V2 audit of V1 (what user screenshots + code inspection confirmed)
- **Typography:** Instrument Serif narrow display headings != modern tech
  brand; italic accent words everywhere; hierarchy inconsistent between
  hero/auth/subpages. -> Geist throughout (see direction below).
- **Homepage:** hero has excessive empty space; right rail is a plain
  ruled list (product ledger) — reads as a simple list, not a SaaS
  ecosystem; generic card grids repeat; video section interrupts the
  value proposition; CTAs compete (everything orange).
- **Auth:** generic centered card, 3px orange top border, centered serif
  heading; contact notice visually dominant; no brand storytelling;
  Google button floats disconnected from the design.
- **Header:** functional but plain; condensed nav items, heavy dual
  Log in/Sign Up buttons; logo+wordmark oversized vs nav.
- **Keep from V1:** AA muted-text fix, skip-link/focus, reduced-motion
  safety, honest status data, lite YouTube facade, reveal choreography.

## V2 implementation notes (post-screenshot fixes)
- The first CSS rewrite was initially assembled with misaligned chunks. The
  browser exposed an unclosed dark-scheme block and truncated rules that
  prevented the stylesheet from applying. The file was audited rule by
  rule, repaired, brace-balanced (375/375 before the final typography
  restoration), and re-verified in Chrome.
- Browser inspection confirmed the `.accent-word` rule had also been lost.
  It was restored as upright Geist in the terracotta accent; computed
  style now reports `font-style: normal` and the correct accent colour.
- The product-card abstract bar visual was removed after screenshot review:
  it read as a placeholder rather than a meaningful product representation.
- Mobile-menu Login/Sign Up labels were initially left-aligned because the
  generic mobile row alignment leaked into `.button` anchors. A scoped
  rule now centers those actions.
- A real shared-theme bug was found and fixed: with a stored dark
  preference on an OS-light machine, the provider’s initial OS resolution
  could overwrite it to light. `ThemeProvider` now waits until the stored
  preference has been adopted before following the OS. Browser diagnostics
  before/after prove `data-theme` and background now remain dark.

## Final V2 verification results
- Browser matrix: desktop 1440×900 and mobile 390×844, light/dark, for
  home, login, signup, products, about, contact, and contact-notice login.
  Fresh captures are in `docs/_screenshots-v2/`.
- Font inspection: Geist Sans and Geist Mono are loaded and used for body
  and headings; `.accent-word` is upright and terracotta.
- Interactions verified: Products dropdown opens/Escape closes and returns
  `aria-expanded=false`; mobile menu opens; password visibility toggles
  `password -> text`; theme toggle changes `light -> dark`; stored dark
  preference survives reload.
- Form validation verified: empty email/password login shows the existing
  field errors ("Email is required." / "Password is required.").
- Console: only `/api/auth/me` 503s on the contact page because the local
  backend/session service is not running. No frontend-originated console
  errors were observed in the tested pages.
- `frontend/fixna-web`: TypeScript PASS; Vitest 6 files / 56 tests PASS;
  production build PASS with all existing routes.
- `packages/fixna-design-system`: 19/20 tests pass. One pre-existing test
  failure remains in `theme.test.ts` at the line-separator assertions
  (lines 117–118 contain empty-string matchers in the checked-in test);
  `theme.ts` itself is unchanged by V2. This failure is unrelated to the
  provider ordering fix, but it means the shared package suite is not
  fully green and should be repaired separately.
- Lint script: `frontend/fixna-web/package.json` defines no `lint`
  script, so no lint command was available to run.

## Files changed by V2 (primary implementation)
- `frontend/fixna-web/src/app/layout.tsx`
- `frontend/fixna-web/src/app/design-system.css`
- `frontend/fixna-web/src/app/fonts/Geist-Variable.woff2`
- `frontend/fixna-web/src/app/fonts/GeistMono-Variable.woff2`
- `frontend/fixna-web/src/app/fonts/GEIST-LICENSE.txt`
- `frontend/fixna-web/src/app/page.tsx`
- `frontend/fixna-web/src/app/login/page.tsx`
- `frontend/fixna-web/src/app/signup/page.tsx`
- `frontend/fixna-web/src/components/ecosystem-console.tsx`
- `frontend/fixna-web/src/components/auth-shell.tsx`
- `frontend/fixna-web/src/components/password-field.tsx`
- `frontend/fixna-web/src/components/product-card.tsx`
- `frontend/fixna-web/src/components/navigation.tsx`
- `frontend/fixna-web/src/components/footer.tsx`
- `frontend/fixna-web/v2-shots.mjs`
- `frontend/fixna-web/diag-theme.mjs`
- `packages/fixna-design-system/src/ThemeProvider.tsx`
- `docs/_screenshots-v2/` (verification captures)
- `docs/fixna-web-redesign-v2-progress.md` (this tracker)

## V2 design direction — "Fixna Platform" (light-first enterprise)
- **Concept:** one engineering platform, five focused products, one shared
  identity/session. Signature visual: an original **ecosystem console**
  built from real UI (mini app windows for the 5 products connected to a
  central Fixna platform core, with honest LIVE/MVP status) — replaces the
  ledger list. No fake screenshots, no invented metrics.
- **Type:** Geist Sans everywhere (display -> metadata). Geist Mono for
  micro-labels/indices only. Removed: Instrument Serif + IBM Plex Mono
  from fixna-web (shared package tokens untouched; local `--font-sans` /
  `--font-mono` overrides map Geist). Fluid clamp scale, tight tracking on
  display, comfortable leading on body.
- **Colour:** retain warm-neutral light-first system + terracotta accent
  (`#b64d2e`) used sparingly (primary CTA, active states, status accents).
  Surfaces/borders/text from shared tokens; page background uses a very
  subtle warm tint + fine grid/graph-paper texture in hero only (no
  gradients/glass/blobs). Dark theme fully supported via shared tokens.
- **Hero composition:** compact, dense, credible — headline + sub + clear
  CTA hierarchy (one primary, one ghost) on the left; ecosystem console
  visual on the right/below; trust strip = real stack names.
- **Auth:** split-screen >=1024px (brand/ecosystem panel | form panel),
  stacked simplified panel on mobile. Contact notice becomes a quiet
  info line (icon + muted text, no heavy box). Password visibility toggle.
  Google button integrated as first-class option.
- **Sections kept (meaningful content only):** hero+ecosystem, products
  (distinctive cards w/ mini-visuals), capabilities (index rows), process
  (numbered path), consulting strip, technology foundations, industries,
  philosophy, CTA. Video section demoted/removed from homepage flow if it
  still feels interruptive after first screenshot pass (component kept).

## Checklist
- [x] Phase 0 — Skill invoked; V1 audit (code + screenshots described by
      user); inspected layout/fonts/tokens/products/auth/nav/footer/
      subpages; confirmed Playwright+Chrome tooling; no forgot-password
      flow exists.
- [x] Phase 1 — Tracker created (this file).
- [x] Phase 2 — Baseline: typecheck + tests + production build on V1 code.
- [x] Phase 3 — Geist installed + wired (`layout.tsx`); serif/mono removed
      from fixna-web; local font token overrides in `design-system.css`.
      (Note: npm workspace install was blocked by the unpublished private
      `@fixna/auth-client@1.0.0`, so Geist variable fonts were vendored
      under `src/app/fonts/` and loaded with `next/font/local`.)
- [x] Phase 4 — Design system CSS rewrite (typography scale, header, hero,
      ecosystem console, product cards, sections, footer, auth
      split-screen, dark theme, responsive, reduced motion).
- [x] Phase 5 — Homepage restructure (`page.tsx` + ecosystem console
      component).
- [x] Phase 6 — Auth redesign (`auth-shell.tsx` split layout; login/signup
      password toggle + quiet notice; logic untouched).
- [x] Phase 7 — Header/footer polish; subpages inherit (PageHero/
      ProductCard/CtaBand restyle propagates); spot-check all routes.
- [x] Phase 8 — Browser verification: dev server on 3002, Playwright
      screenshots (desktop/mobile x light/dark: home, login, signup,
      contact-notice login), font/console inspection, interactions
      (dropdown, mobile nav, theme, password toggle, form validation).
      Iterate until genuinely premium. Completed across three screenshot
      passes; final fresh matrix is in `docs/_screenshots-v2/`.
- [x] Phase 9 — typecheck + tests + production build; record results.
      fixna-web fully green. Shared design-system: 19/20 tests pass; one
      pre-existing `theme.test.ts` empty-string assertion failure remains
      unrelated to V2 (see verification results above).
- [x] Phase 10 — Final report completed in this file.

## Change log (append per step)
- 2026-12-12: V2 tracker created; audit complete. No code changed yet.
- 2026-12-12: Baseline captured on V1 code — typecheck PASS, 56 tests PASS.
- 2026-12-12: Geist vendored under `frontend/fixna-web/src/app/fonts/` and
  wired with `next/font/local`; Instrument Serif / Inter / IBM Plex Mono
  removed from fixna-web layout.
- 2026-12-12: `design-system.css` rewritten for the light-first enterprise
  system, ecosystem console, split-screen auth, and responsive states.
  Initial chunk misalignment broke the stylesheet; repaired after browser
  diagnosis and re-verified.
- 2026-12-12: Homepage restructured around the ecosystem console; products
  moved directly after the hero and video demoted below the value story.
- 2026-12-12: Login/signup rebuilt as split-screen auth with quiet
  contact notice and password visibility; OAuth, returnTo, and validation
  logic preserved.
- 2026-12-12: Restored the lost Geist typography scale/accent rule after
  computed-style inspection; removed placeholder-like product-card bars;
  centered mobile-menu auth actions.
- 2026-12-12: Fixed shared `ThemeProvider` stored-dark ordering bug and
  verified in Chrome before/after.
- 2026-12-12: Final browser matrix, typecheck, tests, and production
  build completed; results recorded below.

## Verification log
- Baseline (V1): typecheck PASS; 56/56 tests PASS.
- Pass 1 screenshots exposed stylesheet delivery failure (unstyled render);
  root-caused to CSS chunk misalignment and repaired.
- Pass 2 screenshots exposed lost accent/typography rules and stale
  screenshot paths; both corrected and rerun.
- Pass 3 screenshots exposed stored-dark being overwritten to light and
  mobile auth-label misalignment; provider ordering and scoped CSS fixed.
- Final: fresh desktop/mobile × light/dark matrix in
  `docs/_screenshots-v2/`; computed Geist/accent styles correct;
  dropdown, mobile menu, password toggle, theme toggle, stored-dark
  persistence, and empty-form validation verified.
- Final fixna-web: typecheck PASS; 56/56 tests PASS; production build PASS.
- Shared design-system suite: 19/20 PASS; one pre-existing empty-string
  assertion failure in `theme.test.ts` remains unrelated to V2.

## Known limitations / assumptions
- No product screenshots exist in repo -> ecosystem visual is built from
  real UI primitives + honest status data (no fabricated dashboards/metrics).
- Geist variable fonts are vendored (OFL) under `src/app/fonts/` because
  the workspace install cannot resolve the unpublished private
  `@fixna/auth-client@1.0.0`; verified rendered in Chrome via computed
  font-family and `document.fonts`.
- There is no forgot-password route/API/contract in this repo. A password
  visibility toggle was added, but no dead recovery link was invented.
  A real reset flow remains a separate backend/product task.
- Google OAuth was preserved at the code/contract level and the build
  includes `/api/auth/google`; a live Google sign-in was not completed in
  this environment because that requires real Google credentials/session
  interaction. Existing error/loading handling remains unchanged.
- Contact-page `/api/auth/me` returns 503 locally when the backend/session
  service is unavailable; the page still renders its signed-out gate.
- The shared design-system test suite has one pre-existing failure in
  `theme.test.ts` (empty-string line-separator assertions). `theme.ts` was
  not changed by V2; repair that test separately.
- `frontend/fixna-web` has no lint script, so lint could not be run.

## Next step
V2 implementation and verification are complete. Recommended follow-ups:
(1) repair the pre-existing design-system line-separator test assertions;
(2) decide whether to implement a real forgot-password backend flow;
(3) capture real product screenshots if leadership wants richer product
visuals beyond the honest ecosystem console.

  safety, honest status data, lite YouTube facade, reveal choreography.
