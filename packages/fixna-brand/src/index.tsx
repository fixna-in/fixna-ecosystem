export type BrandMarkProps = {
  className?: string;
  width?: number;
  height?: number;
};

/** Canonical FIXNA TECH brand mark shared across all products. */
export function BrandMark({ className, width = 42, height = 44 }: BrandMarkProps) {
  return (
    <svg
      className={className}
      width={width}
      height={height}
      viewBox="0 0 42 44"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <circle cx="21" cy="22" r="20" fill="none" stroke="#0066ff" strokeWidth="2" />
      <path d="M14 16h8c1.1 0 2 0.9 2 2v2c0 1.1-0.9 2-2 2h-4v8c0 1.1-0.9 2-2 2h-4c-1.1 0-2-0.9-2-2v-2c0-1.1 0.9-2 2-2h4v-8c0-1.1 0.9-2 2-2Z" fill="#fff" />
      <circle cx="22" cy="13" r="3" fill="#ffa500" />
      <path d="M21 13v2" stroke="#ffa500" strokeWidth="2" strokeLinecap="round" />
    </svg>
  );
}

export const BRAND_MARK_SVG = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 42 44" fill="none" role="img" aria-label="FIXNA TECH">
  <circle cx="21" cy="22" r="20" fill="none" stroke="#0066ff" strokeWidth="2"/>
  <path d="M14 16h8c1.1 0 2 0.9 2 2v2c0 1.1-0.9 2-2 2h-4v8c0 1.1-0.9 2-2 2h-4c-1.1 0-2-0.9-2-2v-2c0-1.1 0.9-2 2-2h4v-8c0-1.1 0.9-2 2-2Z" fill="#fff"/>
  <circle cx="22" cy="13" r="3" fill="#ffa500"/>
  <path d="M21 13v2" stroke="#ffa500" strokeWidth="2" strokeLinecap="round"/>
</svg>`;
