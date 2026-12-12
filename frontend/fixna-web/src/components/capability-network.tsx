"use client";

import { useState } from "react";
import { capabilityAreas } from "@/content/design";

/**
 * Interactive capability network (homepage, below the hero grid).
 *
 * The five capability domains are real <button> chips joined by CSS
 * connector lines — hover, focus, tap, and Enter/Space all work natively,
 * unlike the previous SVG <g> approach whose targets scaled down to a few
 * pixels inside the narrow hero column.
 */
export function CapabilityNetwork() {
  const [activeIndex, setActiveIndex] = useState<number | null>(null);
  const active = capabilityAreas[activeIndex ?? -1] ?? null;

  return (
    <section className="network-section" aria-labelledby="network-title">
      <div className="container">
        <div className="network-head">
          <h2 id="network-title" className="network-title">How our capabilities connect</h2>
          <p className="network-subtitle">
            The five domains that power Fixna&apos;s technology offering. Select one to see how it fits.
          </p>
        </div>

        <div className="network-flow">
          {capabilityAreas.map((cap, index) => (
            <div className="network-step" key={cap.id}>
              <button
                type="button"
                className={`network-chip${activeIndex === index ? " network-chip--active" : ""}`}
                aria-pressed={activeIndex === index}
                aria-controls="network-detail"
                onMouseEnter={() => setActiveIndex(index)}
                onMouseLeave={() => setActiveIndex(null)}
                onFocus={() => setActiveIndex(index)}
                onBlur={() => setActiveIndex(null)}
                onClick={() => setActiveIndex(index)}
              >
                <span className="network-chip__dot" aria-hidden="true" />
                <span className="network-chip__label">{cap.title}</span>
              </button>
              {index < capabilityAreas.length - 1 ? (
                <span className="network-connector" aria-hidden="true"><span /></span>
              ) : null}
            </div>
          ))}
        </div>

        <div
          id="network-detail"
          className="network-detail"
          aria-live="polite"
          aria-label="Selected capability details"
        >
          {active ? (
            <div className="network-details__card">
              <h3>{active.title}</h3>
              <p>{active.description}</p>
              <ul>
                {active.items.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
              <p className="detail-approach"><strong>Approach:</strong> {active.approach}</p>
              <p className="detail-outcome"><strong>Outcome:</strong> {active.outcome}</p>
            </div>
          ) : (
            <div className="network-details__card network-details__card--empty">
              <p>Hover, tap, or tab to a capability above to see its scope, approach, and typical outcome.</p>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
