"use client";

import { useState } from "react";
import { capabilityAreas } from "@/content/design";

/**
 * Interactive capability area tabs ("What We Build").
 *
 * Avoids identical cards: each capability area is a tab panel with its own
 * description, service list, approach line and typical outcome. Keyboard
 * navigation works natively because tabs are real <button>s inside a
 * <div role="tablist">.
 */
export function CapabilityTabs() {
  const [activeId, setActiveId] = useState<string | null>(
    capabilityAreas[0]?.id ?? null
  );

  const active = capabilityAreas.find((c) => c.id === activeId);

  return (
    <section className="capability-section" id="what-we-build">
      <div className="container">
        <div className="section-heading-row">
          <div className="section-heading">
            <p className="eyebrow">What we build</p>
            <h2>Technology <span className="serif-display">built around real business needs</span>.</h2>
            <p>
              Five capability areas, each with a distinct problem focus and
              delivery style. Capabilities are built incrementally — no
              capability ships until it is testable in production.
            </p>
          </div>
        </div>
        <div className="capability-tabs__root">
          <div className="capability-tabs__nav" role="tablist" aria-label="Capability areas">
            {capabilityAreas.map((capability) => (
              <button
                key={capability.id}
                type="button"
                role="tab"
                aria-selected={activeId === capability.id}
                aria-controls={`cap-panel-${capability.id}`}
                id={`cap-tab-${capability.id}`}
                className={`capability-tabs__tab ${
                  activeId === capability.id ? "capability-tabs__tab--active" : ""
                }`}
                onClick={() => setActiveId(capability.id)}
              >
                {capability.title}
              </button>
            ))}
          </div>
          <div className="capability-tabs__panels">
            {capabilityAreas.map((capability) => (
              <section
                key={capability.id}
                id={`cap-panel-${capability.id}`}
                role="tabpanel"
                aria-labelledby={`cap-tab-${capability.id}`}
                hidden={activeId !== capability.id}
                className={`capability-tabs__panel ${
                  activeId === capability.id ? "capability-tabs__panel--active" : ""
                }`}
              >
                <div className="capability-tabs__panel-content">
                  <div className="capability-tabs__meta">
                    <h3>{capability.title}</h3>
                    <p>{capability.description}</p>
                    <div className="capability-tabs__items">
                      {capability.items.map((item) => (
                        <span key={item} className="capability-tabs__chip">{item}</span>
                      ))}
                    </div>
                  </div>
                  <div className="capability-tabs__detail">
                    <div className="capability-tabs__detail-card">
                      <p className="eyebrow">How it is delivered</p>
                      <p>{capability.approach}</p>
                    </div>
                    <div className="capability-tabs__detail-card">
                      <p className="eyebrow">Typical outcome</p>
                      <p>{capability.outcome}</p>
                    </div>
                  </div>
                </div>
              </section>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
