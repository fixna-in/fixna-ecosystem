import { company } from "@/content/company";
import { approachSteps } from "@/content/design";
import { canonicalFor } from "@/lib/canonical";
import { PageHero } from "@/components/page-hero";
import { SectionHeading } from "@/components/section-heading";
import { CtaBand } from "@/components/cta-band";
import { ProductCard } from "@/components/product-card";
import { technologyGroups } from "@/content/technology";
import { products } from "@/content/products";

const beliefs = [
  {
    title: "Practical technology wins",
    text: "The best technology is the one the business can operate, maintain, and evolve — not the one that looks impressive in a demo.",
  },
  {
    title: "Architecture before complexity",
    text: "Design decisions are made explicit: what to keep, what to change, and what each choice costs in delivery and operations.",
  },
  {
    title: "AI with purpose",
    text: "AI is applied where it creates measurable value, with human review built in — advisory first, automation only where it earns its place.",
  },
  {
    title: "Reliability over novelty",
    text: "Systems that hold up in production matter more than fashionable tooling. We choose mature, observable, operable platforms.",
  },
  {
    title: "Business problem first",
    text: "Every engagement starts with the business problem, constraints, and the measurable outcome — technology follows.",
  },
  {
    title: "Maintainability is a feature",
    text: "Clear boundaries, readable code, and documented trade-offs keep systems understandable long after launch.",
  },
];

export const metadata = {
  title: "About Fixna — Engineering practical technology for an intelligent future",
  description:
    "Fixna is a technology and product engineering company building modern software, AI-powered solutions and intelligent automation. Learn our engineering philosophy, technology focus, and product ecosystem.",
  ...canonicalFor("/about"),
};

export default function AboutPage() {
  return (
    <>
      <PageHero
        kicker="About Fixna"
        title="Engineering practical technology for a more intelligent digital future."
        accent=""
        lede="Fixna is a technology and product engineering company. We design and build modern software, AI-powered solutions and intelligent automation for businesses facing real operational complexity."
        meta={["Product engineering", "Cloud architecture", "AI & automation", "Enterprise architecture"]}
      >
        <div className="hero-stat-card">
          <span>Who we are</span>
          <strong>A technology &amp; product engineering company</strong>
          <small>{company.tagline}</small>
        </div>
      </PageHero>

      <section className="page-section" aria-labelledby="who-title">
        <div className="container">
          <SectionHeading
            eyebrow="Who We Are"
            title={<>What Fixna does — and <em className="accent-word">why we build it</em>.</>}
            description="We design and build practical software, cloud-native platforms, AI-enabled products, and intelligent automation for specific, named workflows — in production, not in a demo."
            titleId="who-title"
          />
          <div className="grid why-grid">
            {[
              {
                title: "What Fixna does",
                text: "We build products, platforms, integrations, cloud systems, and AI-enabled solutions for real business problems — with honest status notes before anyone commits.",
              },
              {
                title: "Why Fixna builds products",
                text: "Software should make operations clearer, faster, and more reliable — and prove it in production, not in a slide deck.",
              },
              {
                title: "How we approach software engineering",
                text: "Understandable systems, focused delivery, and measurable outcomes. Complexity only where it pays for itself.",
              },
              {
                title: "How we approach AI and automation",
                text: "Advisory first: AI drafts, a human reviews, and automation is added only where the output measurably helps the workflow.",
              },
            ].map((item, index) => (
              <article className="card" key={item.title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{item.title}</h3>
                <p>{item.text}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="philosophy-title">
        <div className="container">
          <SectionHeading
            eyebrow="Our Engineering Philosophy"
            title={<>Architecture first. Complexity only <em className="accent-word">where it earns its place</em>.</>}
            description="Six principles guide every design decision, every delivery stage, and every trade-off we name out loud."
            titleId="philosophy-title"
          />
          <div className="process-list" style={{ maxWidth: "820px" }}>
            {approachSteps.map((step) => (
              <li key={step.number}>
                <strong>{step.number}</strong>
                <div>
                  <h3>{step.title}</h3>
                  <p>{step.description}</p>
                </div>
              </li>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section" aria-labelledby="beliefs-title">
        <div className="container">
          <SectionHeading
            eyebrow="What We Believe"
            title={<>Six operating principles that keep technology <em className="accent-word">practical</em>.</>}
            description="These are not slogans — they show up in how we scope, size, and sequence every engagement."
            titleId="beliefs-title"
          />
          <div className="grid card-grid-3">
            {beliefs.map((belief, index) => (
              <article className="card card--interactive" key={belief.title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{belief.title}</h3>
                <p>{belief.text}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="tech-title">
        <div className="container">
          <SectionHeading
            eyebrow="Our Technology Focus"
            title={<>Proven foundations chosen for <em className="accent-word">maintainability</em>.</>}
            description="We select established, operable tools — not novelty for its own sake — so the platforms we deliver stay supportable after launch."
            titleId="tech-title"
          />
          <div className="grid technology-grid">
            {technologyGroups.map((group) => (
              <article className="card technology-group" key={group.title}>
                <h3>{group.title}</h3>
                <ul>
                  {group.items.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section" aria-labelledby="ecosystem-title">
        <div className="container">
          <SectionHeading
            eyebrow="Our Product Ecosystem"
            title={<>Focused products, each <em className="accent-word">built for a named workflow</em>.</>}
            description="Five independently deployable products share one engineering discipline and one identity system — with honest status notes on every card."
            titleId="ecosystem-title"
          />
          <div className="grid card-grid-3">
            {products.map((product, index) => (
              <ProductCard key={product.id} product={product} index={index} />
            ))}
          </div>
        </div>
      </section>

      <CtaBand
        eyebrow="Work with Fixna"
        title="Have a problem worth engineering properly?"
        description="Tell us what you are building or modernizing. We reply by email with a clear engineering path — including when the honest answer is “you don’t need us for this.”"
        secondaryHref="/what-we-do"
        secondaryLabel="See what we do"
        titleId="about-cta-title"
      />
    </>
  );
}
