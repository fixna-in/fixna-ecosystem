import Link from "next/link";
import { capabilities } from "@/content/capabilities";
import { siteUrl } from "@/lib/site-url";
import { PageHero } from "@/components/page-hero";
import { CtaBand } from "@/components/cta-band";

export const metadata = {
  title: "Capabilities",
  description: "Product engineering, solution architecture, modernization, event-driven systems, AI, automation, observability, and technical consulting.",
  // Legacy duplicate of /what-we-do — kept live for old links, canonicalized.
  alternates: { canonical: `${siteUrl}/what-we-do` },
  robots: { index: false, follow: true },
};

export default function CapabilitiesPage() {
  return (
    <>
      <PageHero
        kicker="Capabilities"
        title="Turn technical complexity into"
        accent="practical delivery."
        lede="Fixna helps businesses define the right problem, design the right system, and deliver it with confidence. This page is kept for older links — the canonical overview lives at What We Do."
        meta={["8 capabilities", "Problem → action → outcome", "Canonical: What We Do"]}
        actions={
          <Link className="button button-secondary button--lg" href="/what-we-do">
            Open What We Do instead →
          </Link>
        }
      />

      <section className="page-section" aria-labelledby="capabilities-detail-title">
        <div className="container">
          <div className="section-heading">
            <p className="eyebrow">Capability detail</p>
            <h2 id="capabilities-detail-title">The problem, the work, <em className="accent-word">the outcome</em>.</h2>
            <p>Each capability below names the problem it solves, how Fixna actually approaches it, and the outcome to expect.</p>
          </div>
          <div className="grid card-grid-3">
            {capabilities.map((capability, index) => (
              <article className="card" key={capability.title}>
                <span className="card-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{capability.title}</h3>
                <ul className="content-list content-list--spaced">
                  <li><strong>Problem</strong><span>{capability.problem}</span></li>
                  <li><strong>How Fixna approaches it</strong><span>{capability.approach}</span></li>
                  <li><strong>Typical outcome</strong><span>{capability.outcome}</span></li>
                </ul>
              </article>
            ))}
          </div>
        </div>
      </section>

      <CtaBand
        eyebrow="Canonical overview"
        title="The full capabilities story lives on What We Do."
        description="Same eight capabilities, tighter narrative, and the process behind them. This legacy page stays live only so older links keep working."
        secondaryHref="/what-we-do"
        secondaryLabel="Open What We Do"
        titleId="capabilities-cta-title"
      />
    </>
  );
}
