import type { ReactNode } from "react";
import { Reveal } from "@/components/reveal";

/**
 * Shared subpage hero (editorial direction): kicker, serif display title
 * with an optional italic accent, lede, optional actions/rail content,
 * and a meta strip. Replaces the repeated ad-hoc page-hero markup.
 */
export function PageHero({
  kicker,
  title,
  accent,
  lede,
  children,
  actions,
  meta,
  compact = false,
}: {
  kicker: string;
  title: ReactNode;
  /** Italic serif word(s) rendered after the title, in the accent colour. */
  accent?: string;
  lede?: ReactNode;
  /** Right-rail content (stat card, ledger, table of contents…). */
  children?: ReactNode;
  actions?: ReactNode;
  meta?: string[];
  compact?: boolean;
}) {
  return (
    <section className={`page-hero${compact ? " page-hero--compact" : ""}`}>
      <div className="container page-hero__inner">
        <Reveal>
          <p className="page-kicker">{kicker}</p>
          <h1>
            {title}
            {accent ? <> <em className="accent-word">{accent}</em></> : null}
          </h1>
          {lede ? <p>{lede}</p> : null}
          {actions ? <div className="hero-actions page-hero__actions">{actions}</div> : null}
        </Reveal>
        {children ? (
          <Reveal className="page-hero__rail" delay={140}>
            {children}
          </Reveal>
        ) : null}
      </div>
      {meta && meta.length > 0 ? (
        <div className="container">
          <p className="page-hero__meta">{meta.join("  ·  ")}</p>
        </div>
      ) : null}
    </section>
  );
}
