import type { ReactNode } from "react";

/**
 * Shared section heading: mono eyebrow rule, serif title, optional lede.
 * `titleId` lets the wrapping <section aria-labelledby> point at the h2.
 */
export function SectionHeading({
  eyebrow,
  title,
  description,
  titleId,
  align = "left",
}: {
  eyebrow: string;
  title: ReactNode;
  description?: string;
  titleId?: string;
  align?: "left" | "center";
}) {
  return (
    <div className={`section-heading${align === "center" ? " section-heading--center" : ""}`}>
      <p className="eyebrow">{eyebrow}</p>
      <h2 id={titleId}>{title}</h2>
      {description && <p>{description}</p>}
    </div>
  );
}
