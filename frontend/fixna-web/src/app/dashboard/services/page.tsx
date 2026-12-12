import Link from "next/link";
import { services, capabilityAreas } from "@/content/design";
import { capabilities } from "@/content/capabilities";
import { ContactLink } from "@/components/contact-link";

const PORTAL_SERVICE_AREAS = [
  {
    title: "Technology Consulting",
    href: "/consulting",
    cta: "Explore consulting",
    detail:
      "Architecture reviews, technical leadership, and engineering advisory — plain-language trade-offs sized to the decision.",
  },
  {
    title: "Solution Architecture",
    href: "/what-we-do#solution-architecture-modernisation",
    cta: "Review an architecture",
    detail:
      "Explicit trade-offs on paper before code: what to keep, what to change, and what each choice costs.",
  },
  {
    title: "AI & GenAI Engineering",
    href: "/what-we-do#ai-genai-engineering",
    cta: "Explore an AI engagement",
    detail:
      "LLM integration, RAG and intelligent assistants with human review built in — advisory first, automation where it measurably helps.",
  },
  {
    title: "Automation",
    href: "/what-we-do#intelligent-automation",
    cta: "Automate a workflow",
    detail:
      "Workflow orchestration, document processing, and system-to-system integrations behind one dependable contract per boundary.",
  },
  {
    title: "Cloud & Platform Engineering",
    href: "/what-we-do#cloud-platform-engineering",
    cta: "Plan a cloud platform",
    detail:
      "Cloud-native architecture, containerisation, CI/CD, and observability — platforms your team can deploy and operate.",
  },
  {
    title: "Product Engineering",
    href: "/what-we-do#product-application-engineering",
    cta: "Start a product project",
    detail:
      "SaaS platforms, enterprise applications, and API-first systems delivered in staged, testable increments.",
  },
] as const;

/**
 * My Services (portal).
 *
 * Discovery only: Fixna has no self-serve booking/project backend for the
 * corporate portal, so each area links to its public service page and the
 * signed-in contact flow (`/contact`, which requires this same session).
 * No fake booking or project-management UI is presented.
 */
export default function DashboardServicesPage() {
  return (
    <div className="portal-page">
      <header className="portal-page-head">
        <p className="eyebrow">My Services</p>
        <h1>Fixna services</h1>
        <p className="portal-page-sub">
          Discover how Fixna can help, then start a conversation. As a
          signed-in user you can use the contact form directly — enquiries
          are recorded against your account.
        </p>
      </header>

      <div className="portal-product-grid">
        {PORTAL_SERVICE_AREAS.map((area) => (
          <article key={area.title} className="portal-product-card">
            <h3>{area.title}</h3>
            <p className="portal-product-card__desc">{area.detail}</p>
            <div className="portal-product-card__actions">
              <Link className="button button-secondary" href={area.href}>
                {area.cta} <span className="button-arrow" aria-hidden="true">→</span>
              </Link>
            </div>
          </article>
        ))}
      </div>

      <section className="portal-panel" aria-labelledby="services-detail-title">
        <h2 id="services-detail-title">Service detail</h2>
        <p className="portal-panel-sub">
          The same service catalogue as the public site — business problem,
          what Fixna can build, technologies, and expected value.
        </p>
        <div className="portal-service-detail-list">
          {services.map((service) => (
            <article key={service.id} className="portal-service-detail" id={service.id}>
              <h3>{service.title}</h3>
              <p>{service.description}</p>
              <dl>
                <div>
                  <dt>Business problem</dt>
                  <dd>{service.problem}</dd>
                </div>
                <div>
                  <dt>What Fixna can build</dt>
                  <dd>{service.build}</dd>
                </div>
                <div>
                  <dt>Expected value</dt>
                  <dd>{service.value}</dd>
                </div>
              </dl>
              <p className="portal-service-tags" aria-label={`${service.title} technologies`}>
                {service.technologies.map((t) => (
                  <span key={t} className="badge">{t}</span>
                ))}
              </p>
              <ContactLink className="button button-secondary">
                {service.cta} <span aria-hidden="true">→</span>
              </ContactLink>
            </article>
          ))}
        </div>
      </section>

      <section className="portal-panel" aria-labelledby="capability-areas-title">
        <h2 id="capability-areas-title">Capability areas</h2>
        <div className="portal-service-detail-list">
          {capabilityAreas.map((area) => (
            <article key={area.id} className="portal-service-detail">
              <h3>{area.title}</h3>
              <p>{area.description}</p>
            </article>
          ))}
          {capabilities.slice(0, 4).map((capability) => (
            <article key={capability.title} className="portal-service-detail">
              <h3>{capability.title}</h3>
              <p>{capability.description}</p>
              <p className="form-note">Typical outcome: {capability.outcome}</p>
            </article>
          ))}
        </div>
        <p className="portal-panel-sub">
          <Link className="section-link" href="/what-we-do">
            See everything on the public Services page →
          </Link>
        </p>
      </section>
    </div>
  );
}
