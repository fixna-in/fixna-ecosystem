import Link from "next/link";
import type { ReactNode } from "react";
import { ContactLink } from "@/components/contact-link";

/**
 * Shared dark-ink closing CTA (the one high-contrast moment per page).
 * `variant="card"` renders inside a container; `variant="band"` renders
 * a full-bleed band whose inner card spans the container.
 */
export function CtaBand({
  eyebrow,
  title,
  description,
  primaryLabel = "Start a conversation",
  secondaryHref,
  secondaryLabel,
  variant = "band",
  titleId,
}: {
  eyebrow: string;
  title: ReactNode;
  description?: string;
  primaryLabel?: string;
  secondaryHref?: string;
  secondaryLabel?: string;
  variant?: "band" | "card";
  titleId?: string;
}) {
  const inner = (
    <>
      <div>
        <p className="eyebrow">{eyebrow}</p>
        <h2 id={titleId}>{title}</h2>
        {description ? <p className="cta-band__desc">{description}</p> : null}
      </div>
      <div className="cta-actions">
        <ContactLink className="button button-primary button--lg">{primaryLabel}</ContactLink>
        {secondaryHref ? (
          <Link className="button button-ghost button--lg" href={secondaryHref}>
            {secondaryLabel}
          </Link>
        ) : null}
      </div>
    </>
  );

  if (variant === "card") {
    return (
      <section className="cta-band" aria-labelledby={titleId}>
        <div className="container">
          <div className="cta-card">{inner}</div>
        </div>
      </section>
    );
  }

  return (
    <section className="cta-band" aria-labelledby={titleId}>
      <div className="container cta-band__inner">{inner}</div>
    </section>
  );
}
