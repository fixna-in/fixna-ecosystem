import { consultingExpertise, engagementModels } from "@/content/consulting";
import { canonicalFor } from "@/lib/canonical";
import { ContactLink } from "@/components/contact-link";
import { PageHero } from "@/components/page-hero";
import { SectionHeading } from "@/components/section-heading";
import { CtaBand } from "@/components/cta-band";

export const metadata = {
  title: "Consulting",
  description: "Technology consulting, architecture design, cloud modernization, Kafka, Java, AI, and engineering advisory from Fixna.",
  ...canonicalFor("/consulting"),
};

const entryPoints = [
  { title: "Architecture Review", text: "Define the technical direction and make trade-offs explicit — what to keep, what to change, and what it will cost to move.", label: "Start with an architecture review" },
  { title: "Cloud Modernization Assessment", text: "Design cloud-native platforms that are secure, observable, and scalable — with a migration path that keeps the lights on.", label: "Assess a modernization" },
  { title: "AI Workflow Assessment", text: "Identify high-value AI use cases and build responsible workflows — advisory first, automation only where it measurably helps.", label: "Assess an AI workflow" },
];

export default function ConsultingPage() {
  return (
    <>
      <PageHero
        kicker="Fixna Consulting"
        title="Technical leadership for"
        accent="ambitious engineering work."
        lede="We help teams clarify the architecture, reduce uncertainty, and deliver complex technology initiatives with confidence — from a two-week review to fractional architecture support."
        meta={["Architecture reviews", "Cloud & Kafka", "Java · Spring Boot · AI"]}
        actions={
          <ContactLink className="button button-primary button--lg">
            Discuss a technology challenge <span className="button-arrow" aria-hidden="true">→</span>
          </ContactLink>
        }
      >
        <div className="hero-stat-card">
          <span>Engagement styles</span>
          <strong>Review to fractional</strong>
          <small>Start with a focused assessment, or embed architecture leadership for the duration of a programme.</small>
        </div>
      </PageHero>

      <section className="page-section" aria-labelledby="consulting-overview-title">
        <div className="container">
          <SectionHeading
            eyebrow="Consulting overview"
            title={<>From architecture reviews to <em className="accent-word">implementation support</em>.</>}
            description="Three common entry points. Each maps directly to the expertise and engagement models below — and each starts with a conversation about your requirement."
            titleId="consulting-overview-title"
          />
          <div className="grid card-grid-3">
            {entryPoints.map((service, index) => (
              <article className="card card--interactive" key={service.title}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{service.title}</h3>
                <p>{service.text}</p>
                <ContactLink className="button button-secondary" ariaLabel={`${service.label} — contact Fixna`}>
                  {service.label} →
                </ContactLink>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="consulting-expertise-title">
        <div className="container">
          <SectionHeading
            eyebrow="Expertise"
            title={<>Practical consulting across the <em className="accent-word">engineering lifecycle</em>.</>}
            description="Twelve specialisms, one operating principle: decisions that hold up in production, explained in plain language."
            titleId="consulting-expertise-title"
          />
          <div className="grid card-grid-4">
            {consultingExpertise.map((item, index) => (
              <article className="card" key={item}>
                <span className="capability-index">{String(index + 1).padStart(2, "0")}</span>
                <h3>{item}</h3>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="page-section" aria-labelledby="consulting-models-title">
        <div className="container">
          <SectionHeading
            eyebrow="Engagement models"
            title={<>Flexible structures for <em className="accent-word">the work that needs doing</em>.</>}
            description="Pick the lightest model that removes the uncertainty. You can deepen the engagement once the first decision lands."
            titleId="consulting-models-title"
          />
          <div className="grid process-grid">
            {engagementModels.map((model, index) => (
              <article className="card process-card" key={model}>
                <strong>{String(index + 1).padStart(2, "0")}</strong>
                <h3>{model}</h3>
              </article>
            ))}
          </div>
        </div>
      </section>

      <CtaBand
        eyebrow="Let’s discuss your requirement"
        title="Tell us what needs to be built, modernized, or improved."
        description="Bring the requirement, constraints, and deadline. We reply by email with a clear next step — a review, an assessment, or a scoped engagement."
        primaryLabel="Discuss Your Requirement"
        titleId="consulting-cta-title"
      />
    </>
  );
}
