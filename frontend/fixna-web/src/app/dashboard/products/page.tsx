"use client";

import { useState } from "react";
import { usePortalAuth } from "@/components/portal/portal-auth";
import { usePortalProducts } from "@/components/portal/use-portal-products";
import { ProductAccessCard } from "@/components/portal/product-access-card";
import { RequestAssistanceForm } from "@/components/portal/request-assistance-form";
import type { PortalProductCode } from "@/lib/platform-bff";

export default function DashboardProductsPage() {
  const { state, refresh } = usePortalAuth();
  const { entries, status, reload, openCount } = usePortalProducts();
  const [requestFor, setRequestFor] = useState<PortalProductCode | null>(null);

  if (state === "loading" || status === "loading") {
    return (
      <div className="portal-loading" role="status" aria-busy="true">
        <p>Checking your product access…</p>
      </div>
    );
  }

  return (
    <div className="portal-page">
      <header className="portal-page-head">
        <p className="eyebrow">My Products</p>
        <h1>Products &amp; access</h1>
        <p className="portal-page-sub">
          {openCount} of {entries.length} products open on your account.
          Access is granted by your Fixna workspace entitlements — products
          open only when the central service confirms an active entitlement.
        </p>
        <button type="button" className="button button-secondary portal-retry" onClick={reload}>
          Refresh access
        </button>
      </header>

      {openCount === 0 ? (
        <div className="portal-empty" role="status">
          <h2>No products open yet</h2>
          <p>
            Nothing is broken — your account simply has no active product
            workspace yet. Create a workspace where offered, or send a
            Request Assistance enquiry and the Fixna team will help you get
            set up.
          </p>
        </div>
      ) : null}

      <div className="portal-product-grid">
        {entries.map((entry) => (
          <ProductAccessCard
            key={entry.presentation.productCode}
            view={entry}
            access={entry.access}
            accessError={entry.accessError}
            onAccessChanged={() => {
              reload();
              void refresh();
            }}
          />
        ))}
      </div>

      <section className="portal-panel" aria-labelledby="request-assistance-title">
        <h2 id="request-assistance-title">Request assistance</h2>
        <p className="portal-panel-sub">
          Need a product that is not open yet, onboarding help, or pricing
          information? Choose a product and send the Fixna team a request —
          it is recorded against your account.
        </p>
        <div className="portal-request-picker" role="group" aria-label="Choose a product to request">
          {entries.map((entry) => {
            const selected = requestFor === entry.presentation.productCode;
            return (
              <button
                key={entry.presentation.productCode}
                type="button"
                className="portal-chip"
                aria-pressed={selected}
                onClick={() =>
                  setRequestFor(selected ? null : (entry.presentation.productCode as PortalProductCode))
                }
              >
                {entry.presentation.name}
                {entry.access?.operationalAccess ? " (open)" : ""}
              </button>
            );
          })}
        </div>
        {requestFor ? (
          <RequestAssistanceForm
            key={requestFor}
            productCode={requestFor}
            productName={
              entries.find((e) => e.presentation.productCode === requestFor)?.presentation.name ??
              requestFor
            }
            onSubmitted={() => {
              reload();
              void refresh();
            }}
          />
        ) : (
          <p className="portal-panel-sub">Select a product above to open the request form.</p>
        )}
      </section>
    </div>
  );
}
