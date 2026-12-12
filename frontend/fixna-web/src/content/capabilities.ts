export type Capability = {
  title: string;
  description: string;
  /** Concrete delivery detail shown where `description` is already used as the summary line. */
  approach: string;
  problem: string;
  outcome: string;
};

export const capabilities: Capability[] = [
  {
    title: "Product Engineering",
    description: "Build SaaS platforms, internal tools, and business applications.",
    approach: "Scoped in testable stages: a working slice first, then the features that earn their place.",
    problem: "Ideas need a clear product direction and sustainable delivery path.",
    outcome: "A usable product that can evolve with the business.",
  },
  {
    title: "Solution Architecture",
    description: "Turn complex requirements into executable technical designs.",
    approach: "Explicit trade-offs on paper before code: what to keep, what to change, and what each choice costs.",
    problem: "Business needs are difficult to translate into a dependable architecture.",
    outcome: "A design that balances clarity, delivery speed, and operational risk.",
  },
  {
    title: "Cloud & Modernization",
    description: "Modernize legacy systems and move workloads to cloud-native platforms.",
    approach: "Incremental migration behind the existing surface, so the current system keeps running while the new one takes over.",
    problem: "Older systems can slow delivery, increase operational risk, and limit scale.",
    outcome: "A more maintainable platform that is easier to deploy and operate.",
  },
  {
    title: "Event-Driven Systems",
    description: "Design streaming, asynchronous workflows, and distributed integrations.",
    approach: "Events with clear ownership and replayable history — coordination you can inspect, not guess at.",
    problem: "Independent services and systems need dependable coordination.",
    outcome: "A resilient architecture with clearer operational boundaries.",
  },
  {
    title: "AI & GenAI",
    description: "Apply AI to recommendations, workflows, and business automation.",
    approach: "Advisory first: AI drafts, a human reviews, and automation is added only where the output measurably helps.",
    problem: "AI can be added without a clear business or operational goal.",
    outcome: "Focused AI experiences that deliver measurable value.",
  },
  {
    title: "Integration & Automation",
    description: "Connect APIs, systems, and processes across the business.",
    approach: "One dependable contract per system boundary, with failures surfaced instead of silently swallowed.",
    problem: "Disconnected tools create manual work and inconsistent data.",
    outcome: "Cleaner workflows with fewer handoffs and less operational friction.",
  },
  {
    title: "Observability",
    description: "Make systems measurable, diagnosable, and reliable in production.",
    approach: "Tracing, metrics, and structured logs from day one — production behaviour stays explainable on the worst day.",
    problem: "Teams cannot improve what they cannot see or understand.",
    outcome: "Clear operational insight and faster issue resolution.",
  },
  {
    title: "Technical Consulting",
    description: "Provide architecture reviews, technical leadership, and engineering advisory.",
    approach: "Plain-language reviews with named trade-offs, sized to the decision — a focused review or fractional leadership.",
    problem: "Technical decisions need strong business context and engineering judgment.",
    outcome: "A practical path to delivery with fewer avoidable mistakes.",
  },
];
