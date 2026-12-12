import { services, approachSteps } from "@/content/design";
import { capabilities } from "@/content/capabilities";
import { SectionHeading } from "@/components/section-heading";
import { PageHero } from "@/components/page-hero";
import { CtaBand } from "@/components/cta-band";
import { ContactLink } from "@/components/contact-link";
import { canonicalFor } from "@/lib/canonical";

export const metadata = {
  title: "Services — AI, cloud, automation & product engineering",
  description:
    "Fixna services: product & application engineering, AI & GenAI engineering, intelligent automation, cloud & platform engineering, and solution architecture & modernisation.",
  ...canonicalFor("/what-we-do"),
};

export default function WhatWeDoPage() {
  return (
    <>
      <PageHero
        kicker="Services"
        title="Technology built around real business needs."
        accent=""
        lede="We combine product thinking, engineering leadership, cloud expertise, and AI delivery to help businesses move from problem to working software."
        meta={["Product engineering", "AI & GenAI", "Intelligent automation", "Cloud-native"]}
      >
        <div className="hero-stat-card">
          <span>Our starting point</span>
          <strong>Product engineering</strong>
          <small>Architecture before unnecessary complexity — every engagement starts here.</small>
        </div>
      </PageHero>

      <section className="page-section" aria-labelledby="services-title">
        <div className="container">
          <SectionHeading
            eyebrow="Services"
            title={<>Five services, each <em className="accent-word">shaped by the business</em>.</>}
            description="Not technology trends. Every service names the business problem, what we can build, the relevant technologies, and the expected value."
            titleId="services-title"
          />
          <div style={{ display: "grid", gap: "1.5rem" }}>
            {services.map((service, index) => (
              <article className="service-block" key={service.id} id={service.id}>
                <div className="service-block__head">
                  <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                  <h3>{service.title}</h3>
                  <p>{service.description}</p>
                  <div className="service-block__tags" aria-label={`${service.title} technologies`}>
                    {service.technologies.map((t) => (
                      <span key={t} className="badge">{t}</span>
                    ))}
                  </div>
                  <div style={{ marginTop: "1rem" }}>
                    <ContactLink className="button button-secondary" ariaLabel={`${service.title} — contact Fixna`}>
                      {service.cta} <span aria-hidden="true">→</span>
                    </ContactLink>
                  </div>
                </div>
                <div className="service-block__cols">
                  <div className="service-block__meta">
                    <strong>Business problem</strong>
                    <p>{service.problem}</p>
                  </div>
                  <div className="service-block__meta">
                    <strong>What Fixna can build</strong>
                    <p>{service.build}</p>
                  </div>
                  <div className="service-block__value">
                    <strong>Expected value</strong>
                    <p>{service.value}</p>
                  </div>
                </div>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="process-title">
        <div className="container two-column">
          <div>
            <p className="eyebrow">How we work</p>
            <h2 id="process-title">Clear decisions. <em className="accent-word">Measurable progress</em>.</h2>
            <p className="col-lede">
              Six stages you can review as we go. If a stage does not earn its keep for your problem, we skip it — and say why.
            </p>
          </div>
          <ol className="process-list">
            {approachSteps.map((step) => (
              <li key={step.number}>
                <strong>{step.number}</strong>
                <div><h3>{step.title}</h3><p>{step.description}</p></div>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="page-section" aria-labelledby="capabilities-title">
        <div className="container">
          <SectionHeading
            eyebrow="Capabilities"
            title={<>Detailed capabilities behind each service.</>}
            description="Every engagement starts with the requirement and constraints. Each capability names the problem it solves and the outcome it produces."
            titleId="capabilities-title"
          />
          <div className="index-list">
            {capabilities.map((capability, index) => (
              <article className="index-row" key={capability.title}>
                <span className="index-row__number">{String(index + 1).padStart(2, "0")}</span>
                <div>
                  <h3>{capability.title}</h3>
                  <p>{capability.description}</p>
                </div>
                <p className="index-row__outcome">
                  <strong>Typical outcome</strong>
                  {capability.outcome}
                </p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <CtaBand
        eyebrow="Discuss Your Project"
        title="Have a technology challenge worth solving?"
        description="Let's turn your next idea, complex workflow or engineering challenge into a practical technology solution."
        titleId="what-we-do-cta-title"
      />
    </>
  );
}
