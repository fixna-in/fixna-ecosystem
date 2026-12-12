/**
 * V3 redesign content for the Fixna corporate site.
 *
 * All content here is derived from the existing business scope:
 * - capability areas mirror `content/capabilities.ts` scope,
 * - service categories are new groupings (problem / build / technologies /
 *   business value), technologies are taken from
 *   `content/technology.ts` + `content/consulting.ts`.
 * No invented certifications, metrics, or client outcomes.
 */

export type CapabilityArea = {
  id: string;
  title: string;
  description: string;
  items: string[];
  approach: string;
  outcome: string;
};

export const capabilityAreas: CapabilityArea[] = [
  {
    id: "product-engineering",
    title: "Product Engineering",
    description:
      "Build SaaS platforms, web applications, enterprise applications, API-first systems, and scalable backend platforms.",
    items: [
      "SaaS platforms",
      "Web applications",
      "Enterprise applications",
      "API-first systems",
      "Scalable backend platforms",
    ],
    approach:
      "Scoped in testable stages: a working slice first, then the features that earn their place.",
    outcome: "A usable product that can evolve with the business.",
  },
  {
    id: "ai-genai",
    title: "AI & GenAI Engineering",
    description:
      "AI-powered applications, LLM integration, retrieval-augmented generation, intelligent assistants, AI-enabled business workflows, and human-in-the-loop AI systems.",
    items: [
      "AI-powered applications",
      "LLM integration",
      "Retrieval-augmented generation",
      "Intelligent assistants",
      "AI-enabled business workflows",
      "Human-in-the-loop AI systems",
    ],
    approach:
      "Advisory first: AI drafts, a human reviews, and automation is added only where the output measurably helps.",
    outcome: "Focused AI experiences that deliver measurable value.",
  },
  {
    id: "intelligent-automation",
    title: "Intelligent Automation",
    description:
      "Workflow automation, business process orchestration, API integrations, event-driven automation, document processing, and system-to-system integrations.",
    items: [
      "Workflow automation",
      "Business process orchestration",
      "API integrations",
      "Event-driven automation",
      "Document processing",
      "System-to-system integrations",
    ],
    approach:
      "One dependable contract per system boundary, with failures surfaced instead of silently swallowed.",
    outcome: "Cleaner workflows with fewer handoffs and less operational friction.",
  },
  {
    id: "cloud-platform",
    title: "Cloud & Platform Engineering",
    description:
      "Cloud-native architecture, containerisation, CI/CD, DevOps, infrastructure automation, and observability and reliability.",
    items: [
      "Cloud-native architecture",
      "Containerisation",
      "CI/CD",
      "DevOps",
      "Infrastructure automation",
      "Observability and reliability",
    ],
    approach:
      "Established tools with clear operational models, readable code, and deployment paths your team can support.",
    outcome: "A platform that is secure, observable, and scalable.",
  },
  {
    id: "architecture-modernisation",
    title: "Architecture & Modernisation",
    description:
      "Solution architecture, microservices, distributed systems, legacy modernisation, application performance, and enterprise integration.",
    items: [
      "Solution architecture",
      "Microservices",
      "Distributed systems",
      "Legacy modernisation",
      "Application performance",
      "Enterprise integration",
    ],
    approach:
      "Incremental migration behind the existing surface, so the current system keeps running while the new one takes over.",
    outcome: "A more maintainable platform that is easier to deploy and operate.",
  },
];

export type Service = {
  id: string;
  title: string;
  description: string;
  problem: string;
  build: string;
  technologies: string[];
  value: string;
  cta: string;
};

export const services: Service[] = [
  {
    id: "product-application-engineering",
    title: "Product & Application Engineering",
    description: "Custom applications, SaaS platforms, backend systems, and enterprise software.",
    problem:
      "Business processes that are still manual, spreadsheet-driven, or trapped in legacy interfaces.",
    build:
      "Custom web and enterprise applications, SaaS platforms, backend systems, and API-first services, delivered in staged, testable increments.",
    technologies: ["React", "Next.js", "TypeScript", "Java", "Spring Boot", "REST APIs", "PostgreSQL"],
    value: "Applications that match the workflow and can be operated by the business team.",
    cta: "Start a product engineering project",
  },
  {
    id: "ai-genai-engineering",
    title: "AI & GenAI Engineering",
    description: "AI applications, LLM integration, knowledge systems, RAG, and intelligent assistants.",
    problem: "Knowledge and decisions trapped in unstructured documents and chat.",
    build: "AI applications, LLM integration, knowledge assistants and retrieval-augmented generation (RAG) pipelines, with human review built in.",
    technologies: ["Generative AI", "LLM Integration", "RAG", "AI Agents"],
    value: "Answers grounded in enterprise data, with humans in the loop.",
    cta: "Explore an AI engagement",
  },
  {
    id: "intelligent-automation",
    title: "Intelligent Automation",
    description: "Workflow orchestration, document automation, business process automation, and system integration.",
    problem: "Cross-system work that requires manual handoffs.",
    build: "Workflow orchestration, business process automation, document processing, and system-to-system integrations.",
    technologies: ["Workflow Orchestration", "API Integration", "Event-Driven Architecture"],
    value: "Fewer handoffs and more consistent execution.",
    cta: "Automate a workflow",
  },
  {
    id: "cloud-platform-engineering",
    title: "Cloud & Platform Engineering",
    description: "Cloud architecture, containerisation, DevOps, CI/CD, and observability and reliability.",
    problem: "Systems that are hard to scale, deploy, and operate reliably.",
    build: "Cloud-native architecture, containerisation, CI/CD pipelines, DevOps practices, and observability and reliability.",
    technologies: ["Docker", "Cloud Architecture", "CI/CD", "Infrastructure Automation"],
    value: "Platforms that teams can deploy and operate with confidence.",
    cta: "Plan a cloud platform",
  },
  {
    id: "solution-architecture-modernisation",
    title: "Solution Architecture & Modernisation",
    description: "Architecture reviews, distributed systems, microservices, and legacy modernisation.",
    problem: "Legacy systems that are costly to extend and slow to change.",
    build: "Architecture reviews, distributed system design, microservices, and legacy modernisation.",
    technologies: ["Microservices", "Distributed Systems", "Solution Architecture"],
    value: "Modernised systems that are easier to evolve.",
    cta: "Review an architecture",
  },
];

export type ApproachStep = {
  number: string;
  title: string;
  description: string;
};

export const approachSteps: ApproachStep[] = [
  { number: "01", title: "Understand", description: "Define the business problem, users, requirements, and constraints." },
  { number: "02", title: "Design", description: "Choose a practical approach without unnecessary complexity." },
  { number: "03", title: "Build", description: "Deliver production software in clear, testable stages." },
  { number: "04", title: "Modernize", description: "Evolve existing systems without disrupting what already works." },
  { number: "05", title: "Validate", description: "Check performance and quality against the stated outcome." },
  { number: "06", title: "Improve", description: "Use evidence to improve reliability, performance, and business value." },
];

export type WhyFixna = {
  title: string;
  description: string;
};

export const whyFixna: WhyFixna[] = [
  {
    title: "Architecture-first thinking",
    description: "Design decisions are made explicitly, with trade-offs named before code is written.",
  },
  {
    title: "Product-focused engineering",
    description: "Every engagement starts from the workflow, then maps it to maintainable software.",
  },
  {
    title: "Practical AI adoption",
    description: "AI is applied where it creates measurable value, with human review built in.",
  },
  {
    title: "Scalable technology",
    description: "Systems are designed to grow with the business without re-platforming every year.",
  },
  {
    title: "Maintainable software",
    description: "Clear boundaries, readable code, and deployment paths the team can operate.",
  },
  {
    title: "Business-oriented execution",
    description: "Delivery is staged, visible, and measured against real business outcomes.",
  },
];
