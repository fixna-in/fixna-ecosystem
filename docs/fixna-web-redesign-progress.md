# Fixna Corporate Site Redesign — Progress Tracker

> **How to resume in a new task:** Read this file top-to-bottom, then
> `git status` + `git log --oneline -3`. Continue at the first unchecked
> item under "Checklist". Update this file (check the box, append to the
> change/verification logs) after **every** completed step. Do not redo
> completed steps. Scope is frozen unless the user says otherwise.

## Task & frozen decisions
- **Objective:** Professional redesign of the existing website applying the
  Anthropic `frontend-design` skill (invoked via the `skills` tool; the
  `.claude/skills/frontend-design/SKILL.md` path in the brief does not exist
  in this repo — the installed skill was applied instead).
- **Scope (user-confirmed 2026-12-12):** `frontend/fixna-web` corporate site
  ONLY. The 5 product apps and the shared `@fixna/design-system` package are
  out of scope (tokens are consumed, and only locally overridden where noted).
- **Preserve:** Next.js 16.4.5 / React 19 architecture, plain-CSS approach,
  all routes, auth flows (`/login`, `/signup`, `/api/auth/**`), contact gate
  + honeypot + `/api/contact`, central-auth `returnTo` handling, metadata,
  sitemap/robots, honest product-status notes. No backend/API changes.
- **Skill principles applied:** bold intentional direction over generic
  templates; distinctive display typography; dominant colour with sharp
  accent; one orchestrated load moment + purposeful hover states; generous
  negative space; atmosphere via rules/paper texture instead of decorative
  blobs/gradients/glassmorphism; match complexity to a refined vision.

## Design direction (Phase 3 decision)
**"Editorial engineering ledger" — refined minimalism / editorial magazine.**
Fixna sells engineering judgement, so the site should read like a well-set
engineering journal: warm paper (`#fafaf9`), warm ink (`#1c1917`), one
terracotta accent (`#b64d2e`, shared token), Instrument Serif display
headlines with an italic accent word, IBM Plex Mono numbered indices and
micro-labels, hairline rules instead of boxes-everywhere, and one dark ink
CTA moment per page. Differentiation: the hero's right rail is a live
**product ledger** (all 5 products, real status, real links) — proof instead
of a fake dashboard screenshot. No invented stats/testimonials/screenshots.

## Audit findings (Phase 2, condensed)
Strengths: shared light/dark tokens, skip-link, visible focus, semantic
landmarks, per-page metadata/canonical, lite YouTube facade (no tracker
until click), reduced-motion support, honest status notes, working states
for forms (loading/error/success/gate).
Problems found (fix priority):
- P0: Headings render in Inter — the serif token exists but fixna-web never
  imports `base.css`, so display type has no character. → serif display.
- P0: Stale product data in nav/footer (Hospitality "Coming Soon", only 3 of
  5 products) contradicts `src/content/products.ts` (all 5 LIVE). → derive
  from content + `productLinks`.
- P0: Legal pages nest `<main>` inside PageShell's `<main>` (invalid HTML).
- P0: `--muted-foreground` `#8d8781` on `#fafaf9` ≈ 3.5:1 fails WCAG AA for
  small text. → local light-theme override to a darker warm grey.
- P1: Every section is the same card grid — flat hierarchy, no identity.
  Hero has no product visual/proof; video section interrupts the value prop.
- P1: No active-nav state, no Products dropdown; mobile menu lacks product
  completeness; 40–42px targets (theme toggle/menu btn) below 44px.
- P1: Inline `style={{}}` in pages; auth/contact errors not linked via
  `aria-describedby`; capabilities page repeats `description` as "What
  Fixna can do" (should use a distinct line — keep honest, reuse problem/
  outcome structure without duplicating verbatim).
- P2: No load choreography, no dark CTA moment, footer IA thin.

## Checklist
- [x] Phase 1 — Skill read/applied; inspected structure, deps, routes,
      brand assets (BrandMark SVG + icon.svg favicons), tokens, components,
      auth/API surface, responsive rules. Scope confirmed by user.
- [x] Phase 2 — Audit (above). Baseline typecheck/test/build recorded below.
- [x] Phase 3 — Design direction + system (this file + CSS tokens in
      `frontend/fixna-web/src/app/design-system.css`).
- [x] Phase 4 — Header/nav (active state, Products dropdown, complete
      mobile menu, 44px targets) + Footer (all 5 products, honest IA).
- [x] Phase 4 — Home page (ledger hero, reordered proof, editorial sections).
- [ ] Phase 4 — Subpages: products, what-we-do, consulting, technology,
      industries, about, contact, login, signup, capabilities, legal.
- [ ] Phase 5 — Reusable components: `PageHero`, `ProductCard`,
      `StatusBadge`/`CtaBand` improved; `SectionHeading` extended.
- [ ] Phase 6 — Responsive (375/390/768/1366/1440/1920) + WCAG 2.2 AA pass
      (contrast, focus, labels/describedby, semantic fixes, alt text).
- [ ] Phase 7/8 — typecheck + tests + production build; Playwright
      screenshots (desktop/tablet/mobile, light/dark); fix findings.
- [ ] Phase 9 — Final report completed in this file.

## Change log (append per step)
- 2026-12-12: Created this tracker; audit complete. No code changed yet.
- 2026-12-12: Design system CSS (`design-system.css`): serif display scale,
  mono eyebrows, hero ledger, index rows, dark CTA, dropdown/active-nav
  styles, 44px targets, AA `--muted-foreground` overrides, responsive
  breakpoints (1080/980/760/400), reduced-motion reveal. New components:
  `page-hero.tsx`, `product-card.tsx`, `product-ledger.tsx`, `cta-band.tsx`;
  `section-heading.tsx` extended (titleId/align). Header: Products dropdown
  (Escape/outside-click/route-close), active `aria-current`, complete
  mobile product list. Footer: 5 products from content, labelled navs.
  Home: ledger hero, index capabilities, shared ProductCard + CtaBand,
  reordered sections (proof before video), philosophy as semantic list.

## Verification log
- 2026-12-12 baseline: `typecheck` PASS; `vitest` 6 files / 56 tests PASS.

## Known limitations / assumptions
- No photography/product screenshots exist in repo; visuals = typography,
  ledger rail, rules, and existing YouTube thumbnails. No fake metrics.
- Shared tokens unchanged; any contrast fix is a fixna-web-local override.
- Google sign-in, session probe, Sheets contact API are untouched logic.

## Next step
Phase 4: implement CSS + header/footer, then home, then subpages.
