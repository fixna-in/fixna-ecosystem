import { technologyGroups } from "@/content/technology";
import { canonicalFor } from "@/lib/canonical";
import { PageHero } from "@/components/page-hero";
import { CtaBand } from "@/components/cta-band";
import { products } from "@/content/products";

export const metadata = {
  title: "Technology",
  description: "Fixna uses Java, Spring Boot, cloud-native platforms, Kafka, PostgreSQL, Redis, OpenTelemetry, Next.js, React, TypeScript, and AI technologies.",
  ...canonicalFor("/technology"),
};

const principles: [string, string][] = [
  ["Mature over novel", "Tools with clear operational models, readable code, and deployment paths your team can support after launch."],
  ["Observable by default", "Distributed tracing, metrics, and structured logs — so production behaviour is explainable, not mysterious."],
  ["Owned, not rented", "Well-understood data stores and modular boundaries, so you are never trapped by a platform you cannot operate."],
];

export default function TechnologyPage() {
  return (
    <>
      <PageHero
        kicker="Technology"
        title="Built around the"
        accent="right technology choices."
        lede="We choose established, maintainable tools and architectures based on business needs and operational realities — the stack below is what our five live products actually run on."
        meta={["Java · Spring Boot", "Kafka · PostgreSQL · Redis", "Next.js · React · TypeScript"]}
      >
        <div className="hero-stat-card">
          <span>In production today</span>
          <strong>{products.length} products, one proven stack</strong>
          <small>Every group below is exercised daily by the Fixna ecosystem — not a wishlist.</small>
        </div>
      </PageHero>

      <section className="page-section" aria-labelledby="technology-groups-title">
        <div className="container">
          <div className="section-heading">
            <p className="eyebrow">The stack</p>
            <h2 id="technology-groups-title">Seven groups. <em className="accent-word">Zero fashion-chasing</em>.</h2>
            <p>Each tool earns its place by being boring in the best sense: documented, operable, and hireable.</p>
          </div>
          <div className="grid technology-grid">
            {technologyGroups.map((group, index) => (
              <article className="card technology-group" key={group.title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{group.title}</h3>
                <ul aria-label={`${group.title} technologies`}>{group.items.map((item) => <li key={item}>{item}</li>)}</ul>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="technology-principles-title">
        <div className="container">
          <div className="section-heading">
            <p className="eyebrow">How we choose</p>
            <h2 id="technology-principles-title">Practical choices, <em className="accent-word">not novelty for its own sake</em>.</h2>
          </div>
          <div className="grid card-grid-3">
            {principles.map(([title, text], index) => (
              <article className="card" key={title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{title}</h3>
                <p>{text}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <CtaBand
        eyebrow="Have a stack decision to make?"
        title="Bring us the decision. We’ll stress-test the options with you."
        description="Kafka or polling, monolith or services, buy or build — send the context and constraints and we will reply with a clear engineering recommendation."
        secondaryHref="/consulting"
        secondaryLabel="Explore consulting"
        titleId="technology-cta-title"
      />
    </>
  );
}
