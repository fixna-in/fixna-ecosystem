import Link from "next/link";
import { SectionHeading } from "@/components/section-heading";
import { PageHero } from "@/components/page-hero";
import { CtaBand } from "@/components/cta-band";
import { canonicalFor } from "@/lib/canonical";
import { products } from "@/content/products";

export const metadata = {
  title: "Industries",
  description: "Fixna builds practical technology for local businesses, hospitality, professional services, and enterprise technology teams.",
  ...canonicalFor("/industries"),
};

const industries = [
  {
    title: "Local Business",
    description: "Local businesses need clear workflows, better customer engagement, and marketing systems that are easy to operate.",
    problem: "Fragmented tools and limited operational capacity make campaigns difficult to manage consistently.",
    product: "LocalBoost",
  },
  {
    title: "Hospitality",
    description: "Hospitality operations need coordinated service, guest, and business workflows across teams and locations.",
    problem: "Operational complexity creates inconsistent service and makes it harder to scale consistently.",
    product: "Hospitality",
  },
  {
    title: "Professional Services",
    description: "Advisory and service businesses need dependable delivery systems, client visibility, and clear operational processes.",
    problem: "Manual workflows and disconnected tools reduce delivery consistency and visibility.",
    product: "Consulting",
  },
  {
    title: "Enterprise Technology",
    description: "Technology teams need architecture guidance, modernization support, and resilient systems that support growth.",
    problem: "Legacy systems, integrations, and distributed services introduce delivery and operational risk.",
    product: "Technology consulting",
  },
];

export default function IndustriesPage() {
  return (
    <>
      <PageHero
        kicker="Industries"
        title="Technology shaped by the"
        accent="realities of each business."
        lede="Fixna builds products and solutions for the workflows that matter most, without forcing every business into a generic system."
        meta={["Local business", "Hospitality", "Professional services", "Enterprise technology"]}
      >
        <div className="hero-stat-card">
          <span>The Fixna ecosystem</span>
          <strong>{products.length} products across 4 industries</strong>
          <small>Each industry card names the product built for that workflow — and its honest status.</small>
        </div>
      </PageHero>

      <section className="page-section" aria-labelledby="industries-title">
        <div className="container">
          <SectionHeading
            eyebrow="Where we work"
            title={<>Business context is <em className="accent-word">part of the technical solution</em>.</>}
            description="The right technology depends on how work happens, where the constraints are, and what needs to be reliable in production."
            titleId="industries-title"
          />
          <div className="industry-grid industry-grid--detail">
            {industries.map((industry, index) => (
              <article className="industry-card" key={industry.title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{industry.title}</h3>
                <p>{industry.description}</p>
                <div className="industry-card__problem">
                  <strong>Business problem</strong>
                  <p>{industry.problem}</p>
                </div>
                <span className="industry-card__product">{industry.product}</span>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="industries-ecosystem-title">
        <div className="container section-callout">
          <div>
            <p className="eyebrow">The ecosystem</p>
            <h2 id="industries-ecosystem-title">More vertical products are being developed within the Fixna ecosystem.</h2>
            <p className="callout-copy">
              New products follow the same rule: a specific workflow, an honest
              status note, and no capability claimed before it ships.
            </p>
          </div>
          <Link className="button button-secondary button--lg" href="/products">Explore the product ecosystem →</Link>
        </div>
      </section>

      <CtaBand
        eyebrow="Your industry, your workflow"
        title="Tell us how your business actually works. We’ll design for that."
        description="Share the workflow, the constraints, and the team that has to operate it. We reply with a practical engineering path — product, custom build, or modernization."
        secondaryHref="/what-we-do"
        secondaryLabel="See what we do"
        titleId="industries-cta-title"
      />
    </>
  );
}
