import Link from "next/link";
import { approachSteps, whyFixna } from "@/content/design";
import { products } from "@/content/products";
import { technologyGroups } from "@/content/technology";
import { canonicalFor } from "@/lib/canonical";
import { ContactLink } from "@/components/contact-link";
import { VideoSection } from "@/components/video-section";
import { CapabilityNetwork } from "@/components/capability-network";
import { CapabilityTabs } from "@/components/capability-tabs";
import { AiWorkflowDiagram } from "@/components/ai-workflow-diagram";
import { ProductCard } from "@/components/product-card";
import { SectionHeading } from "@/components/section-heading";
import { CtaBand } from "@/components/cta-band";
import { Reveal } from "@/components/reveal";
import { EcosystemConsole } from "@/components/ecosystem-console";

export const metadata = {
  title: "Engineering the next generation of intelligent digital products",
  description:
    "Fixna is a technology and product engineering company building modern software, AI-powered solutions and intelligent automation — from product engineering to cloud architecture and enterprise architecture.",
  ...canonicalFor(""),
};

export default function HomePage() {
  return (
    <>
      <section className="hero" aria-labelledby="hero-title">
        <div className="container hero-grid">
          <Reveal className="hero-copy">
            <p className="eyebrow">Technology · Product Engineering · AI</p>
            <h1 id="hero-title">
              Engineering the next generation of <em className="accent-word">intelligent digital products</em>.
            </h1>
            <p>
              Fixna helps businesses turn complex ideas into scalable software,
              AI-powered solutions and intelligent workflows. From product
              engineering to cloud architecture and automation, we build
              technology designed for real-world impact.
            </p>
            <div className="hero-actions">
              <Link className="button button-primary button--lg" href="/products">
                Explore Our Products <span className="button-arrow" aria-hidden="true">→</span>
              </Link>
              <ContactLink className="button button-secondary button--lg">Discuss Your Project</ContactLink>
            </div>
            <p className="hero-trust">
              Java · Spring Boot · Next.js · Cloud Architecture · AI/GenAI
            </p>
          </Reveal>
          <Reveal className="hero-visual">
            <EcosystemConsole />
          </Reveal>
        </div>
      </section>

      <VideoSection />

      <CapabilityNetwork />

      <CapabilityTabs />

      <section className="section section--tinted" aria-labelledby="products-title">
        <div className="container">
          <div className="section-heading-row">
            <SectionHeading
              eyebrow="Products"
              title={<>Built by Fixna, <em className="accent-word">live in production</em>.</>}
              description="Focused products for specific workflows — each with an honest status note, so availability and integration reality are explicit before you commit."
              titleId="products-title"
            />
            <Link className="section-link" href="/products">Compare all products →</Link>
          </div>
          <div className="grid card-grid-3">
            {products.map((product, index) => (
              <ProductCard key={product.id} product={product} index={index} />
            ))}
          </div>
        </div>
      </section>

      <section className="section" aria-labelledby="ai-title">
        <div className="container">
          <div className="section-heading-row">
            <SectionHeading
              eyebrow="AI & Automation"
              title={<>From intelligent systems to <em className="accent-word">automated operations</em>.</>}
              description="AI, automation and software engineering work together — from application development to workflow orchestration and system integration."
              titleId="ai-title"
            />
          </div>
          <div className="grid capability-grid">
            {[
              "AI application development",
              "LLM integration",
              "Knowledge assistants",
              "Intelligent document processing",
              "Workflow automation",
              "Business system integration",
              "Human-reviewed AI workflows",
              "Enterprise AI integration",
            ].map((topic, index) => (
              <article key={topic} className="card capability-card">
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{topic}</h3>
              </article>
            ))}
          </div>
          <div className="ai-workflow-wrapper" style={{ marginTop: "3rem" }}>
            <AiWorkflowDiagram />
          </div>
          <p style={{ marginTop: "1.5rem", fontSize: "0.85rem", color: "var(--muted-foreground)" }}>
            This is an illustrative capability diagram, not a claim that all these capabilities are already deployed in every Fixna product.
          </p>
        </div>
      </section>

      <section className="section" aria-labelledby="technology-title">
        <div className="container">
          <SectionHeading
            eyebrow="Engineering foundations"
            title={<>Built on <em className="accent-word">proven</em> engineering foundations.</>}
            description="We select established tools for maintainability, clarity, and operational confidence — not novelty for its own sake."
            titleId="technology-title"
          />
          <div className="grid technology-grid">
            {technologyGroups.map((group) => (
              <article className="card technology-group" key={group.title}>
                <h3>{group.title}</h3>
                <ul>
                  {group.items.map((item) => <li key={item}>{item}</li>)}
                </ul>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="section" aria-labelledby="approach-title">
        <div className="container">
          <SectionHeading
            eyebrow="How we work"
            title={<>A practical path from <em className="accent-word">problem to production</em>.</>}
            description="Six disciplined steps, in stages you can review — no surprises between the brief and the build."
            titleId="approach-title"
          />
          <div className="grid process-grid">
            {approachSteps.map((step) => (
              <article className="card process-card" key={step.number}>
                <strong>{step.number}</strong>
                <h3>{step.title}</h3>
                <p>{step.description}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="section page-section--muted" aria-labelledby="why-title">
        <div className="container">
          <SectionHeading
            eyebrow="Why Fixna"
            title={<>Engineering built around <em className="accent-word">real outcomes</em>.</>}
            description="We focus on what holds up in production — architecture, maintainability, and measurable business value."
            titleId="why-title"
          />
          <div className="grid card-grid-3">
            {whyFixna.map((item, index) => (
              <article className="card card--interactive" key={item.title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{item.title}</h3>
                <p>{item.description}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <CtaBand
        eyebrow="Discuss Your Project"
        title="Have a technology challenge worth solving?"
        description="Let's turn your next idea, complex workflow or engineering challenge into a practical technology solution."
        secondaryHref="/what-we-do"
        secondaryLabel="Explore Services"
        titleId="cta-title"
      />
    </>
  );
}
