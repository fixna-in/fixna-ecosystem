import { useId } from "react";

export type BrandMarkProps = {
  className?: string;
  width?: number;
  height?: number;
};

/**
 * Canonical FIXNA TECH brand mark shared across all products -- the single
 * source of truth for the logo. Every app (headers, footers, sidebars, auth
 * screens, favicons) renders this artwork; do not draw local variants.
 *
 * The badge is self-contained: a navy radial disc with the blue double ring,
 * white "FT" lettering and the orange pin, so it stays legible on both light
 * and dark surfaces at any size (the previous white-glyph mark vanished on
 * light cards, which is why auth screens had drifted to a local logo).
 * Square viewBox -- pass equal width/height to avoid letterboxing.
 */
export function BrandMark({ className, width = 42, height = 42 }: BrandMarkProps) {
  const gradientId = `fixna-brand-bg-${useId().replace(/[^a-zA-Z0-9_-]/g, "")}`;
  return (
    <svg
      className={className}
      width={width}
      height={height}
      viewBox="0 0 100 100"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
      focusable="false"
    >
      <defs>
        <radialGradient id={gradientId} cx="50%" cy="42%" r="68%">
          <stop offset="0%" stopColor="#2a4b9b" />
          <stop offset="45%" stopColor="#16295e" />
          <stop offset="78%" stopColor="#0b1533" />
          <stop offset="100%" stopColor="#060a1c" />
        </radialGradient>
      </defs>
      <circle cx="50" cy="50" r="48" fill={`url(#${gradientId})`} stroke="#2f6bff" strokeWidth="3" />
      <circle cx="50" cy="50" r="43" fill="none" stroke="#5b84c8" strokeOpacity="0.55" strokeWidth="1.2" />
      <path d="M27 35h18v6.5H34.5V47H43v6H34.5v11H27Z" fill="#fff" />
      <path d="M48 35h19.5v6.5H61V64h-7V41.5h-6Z" fill="#fff" />
      <circle cx="46.5" cy="27" r="7" fill="#ff9f1a" opacity="0.25" />
      <path d="M46.5 31.5v4.5" stroke="#ff9f1a" strokeWidth="2.2" strokeLinecap="round" />
      <circle cx="46.5" cy="27" r="5" fill="#ff9f1a" />
      <circle cx="46.5" cy="27" r="2.1" fill="#fff" />
    </svg>
  );
}

/** Standalone-file version of the same artwork (favicons, emails, OG assets). */
export const BRAND_MARK_SVG = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" fill="none" role="img" aria-label="FIXNA TECH">
  <defs>
    <radialGradient id="fixna-brand-bg" cx="50%" cy="42%" r="68%">
      <stop offset="0%" stop-color="#2a4b9b"/>
      <stop offset="45%" stop-color="#16295e"/>
      <stop offset="78%" stop-color="#0b1533"/>
      <stop offset="100%" stop-color="#060a1c"/>
    </radialGradient>
  </defs>
  <circle cx="50" cy="50" r="48" fill="url(#fixna-brand-bg)" stroke="#2f6bff" stroke-width="3"/>
  <circle cx="50" cy="50" r="43" fill="none" stroke="#5b84c8" stroke-opacity="0.55" stroke-width="1.2"/>
  <path d="M27 35h18v6.5H34.5V47H43v6H34.5v11H27Z" fill="#fff"/>
  <path d="M48 35h19.5v6.5H61V64h-7V41.5h-6Z" fill="#fff"/>
  <circle cx="46.5" cy="27" r="7" fill="#ff9f1a" opacity="0.25"/>
  <path d="M46.5 31.5v4.5" stroke="#ff9f1a" stroke-width="2.2" stroke-linecap="round"/>
  <circle cx="46.5" cy="27" r="5" fill="#ff9f1a"/>
  <circle cx="46.5" cy="27" r="2.1" fill="#fff"/>
</svg>`;
