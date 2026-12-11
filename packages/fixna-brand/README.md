# Fixna Brand

Shared Fixna brand assets for the ecosystem web applications.

The canonical component and SVG artwork live here. Web applications should import `BrandMark` from `@fixna/brand` instead of maintaining product-local brand implementations.

The mark is the FIXNA TECH badge: a self-contained navy disc (blue double ring, white "FT", orange pin) on a square `0 0 100 100` viewBox, so it reads on light and dark surfaces at any size. Pass equal `width`/`height` props (defaults `42`, square). Use `BRAND_MARK_SVG` — the identical artwork as a standalone string — for favicons (`src/app/icon.svg` / `apple-icon.svg`) and other non-React assets; keep those files in sync with the component above.
