"use client";

import { useState } from "react";

/**
 * AI & Automation — interactive conceptual workflow.
 *
 * Business Inputs → AI Intelligence → Workflow Orchestration →
 * Connected Systems → Human Review / Business Outcomes.
 *
 * Stages are real <button> chips (hover / focus / tap / Enter / Space),
 * replacing the previous SVG <g> implementation whose hover targets were
 * too small and keyboard-inert.
 */

const STAGES = [
  {
    id: "inputs",
    title: "Business Inputs",
    detail: "Documents, data, messages, and events entering the workflow.",
  },
  {
    id: "ai",
    title: "AI Intelligence",
    detail: "LLM integration and RAG — extraction, summarisation, and grounded answers.",
  },
  {
    id: "orchestration",
    title: "Workflow Orchestration",
    detail: "Workflow orchestration and business process orchestration across systems.",
  },
  {
    id: "systems",
    title: "Connected Systems",
    detail: "System-to-system integrations via APIs and event-driven automation.",
  },
  {
    id: "review",
    title: "Human Review / Business Outcomes",
    detail: "Human-in-the-loop review gates before outcomes are committed — advisory first.",
  },
] as const;

export function AiWorkflowDiagram() {
  const [activeId, setActiveId] = useState<string | null>(null);
  const active = STAGES.find((stage) => stage.id === activeId) ?? null;

  return (
    <div className="ai-workflow">
      <div className="network-flow">
        {STAGES.map((stage, index) => (
          <div className="network-step" key={stage.id}>
            <button
              type="button"
              className={`network-chip${activeId === stage.id ? " network-chip--active" : ""}`}
              aria-pressed={activeId === stage.id}
              aria-controls="ai-workflow-detail"
              onMouseEnter={() => setActiveId(stage.id)}
              onMouseLeave={() => setActiveId(null)}
              onFocus={() => setActiveId(stage.id)}
              onBlur={() => setActiveId(null)}
              onClick={() => setActiveId(stage.id)}
            >
              <span className="network-chip__dot" aria-hidden="true" />
              <span className="network-chip__label">{stage.title}</span>
            </button>
            {index < STAGES.length - 1 ? (
              <span className="network-connector" aria-hidden="true"><span /></span>
            ) : null}
          </div>
        ))}
      </div>

      <div
        id="ai-workflow-detail"
        className="network-detail"
        aria-live="polite"
        aria-label="Selected workflow stage details"
      >
        {active ? (
          <div className="network-details__card">
            <h3>{active.title}</h3>
            <p>{active.detail}</p>
          </div>
        ) : (
          <div className="network-details__card network-details__card--empty">
            <p>Hover, tap, or tab to a stage above to see how it fits the flow.</p>
          </div>
        )}
      </div>
    </div>
  );
}
