"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import {
  PortalApiError,
  createTenant,
  type ProductAccessState,
  type RegistryProduct,
} from "@/lib/portal-api";
import type { PortalProductCode } from "@/lib/platform-bff";
import {
  registryStatusLabel,
  type PortalProductPresentation,
} from "@/lib/portal-products";
import { usePortalAuth } from "./portal-auth";

export interface PortalProductView {
  presentation: PortalProductPresentation;
  registry?: RegistryProduct;
}

const ACCESS_STATE_COPY: Record<string, { pill: string; pillClass: string }> = {
  ACTIVE: { pill: "Access active", pillClass: "portal-pill--active" },
  ACCESS_REQUESTED: { pill: "Request in review", pillClass: "portal-pill--requested" },
  INVITATION_PENDING: { pill: "Invitation pending", pillClass: "portal-pill--invitation" },
  MEMBERSHIP_INACTIVE: { pill: "Membership inactive", pillClass: "portal-pill--inactive" },
  ENTITLEMENT_INACTIVE: { pill: "Access inactive", pillClass: "portal-pill--inactive" },
  ONBOARDING_REQUIRED: { pill: "Workspace required", pillClass: "portal-pill--onboarding" },
  DISCOVERY_ONLY: { pill: "Not yet accessible", pillClass: "portal-pill--discovery" },
};

function copyFor(access: ProductAccessState | null) {
  if (!access) return { pill: "Checking access", pillClass: "portal-pill--loading" };
  return (
    ACCESS_STATE_COPY[access.accessState] ?? {
      pill: access.accessState.replaceAll("_", " ").toLowerCase(),
      pillClass: "portal-pill--discovery",
    }
  );
}

/**
 * One product card in the portal. The Open action is rendered ONLY when the
 * backend reports `operationalAccess` (ACTIVE state with an eligible
 * tenant). Every other state shows an honest informational panel with the
 * backend's own `requiredAction` (create workspace / invitation / request).
 */
export function ProductAccessCard({
  view,
  access,
  accessError,
  onAccessChanged,
}: {
  view: PortalProductView;
  access: ProductAccessState | null;
  accessError?: string | null;
  onAccessChanged?: () => void;
}) {
  const { refresh } = usePortalAuth();
  const { presentation, registry } = view;
  const [workspaceOpen, setWorkspaceOpen] = useState(false);
  const [workspaceName, setWorkspaceName] = useState("");
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState<{ kind: "success" | "error"; message: string } | null>(null);

  const copy = copyFor(access);
  const canOpen = Boolean(access?.operationalAccess);
  const productUrl = registry?.productUrl ?? presentation.fallbackUrl;
  const productName = access?.eligibleTenants?.[0]?.tenantName ?? null;

  async function handleCreateWorkspace(event: FormEvent) {
    event.preventDefault();
    const name = workspaceName.trim();
    if (!name || busy) return;
    setBusy(true);
    setFeedback(null);
    try {
      await createTenant(name, presentation.productCode as PortalProductCode);
      setFeedback({
        kind: "success",
        message: `Workspace "${name}" created. ${presentation.name} is now available to open.`,
      });
      setWorkspaceOpen(false);
      setWorkspaceName("");
      onAccessChanged?.();
      void refresh();
    } catch (err) {
      setFeedback({
        kind: "error",
        message:
          err instanceof PortalApiError
            ? err.message
            : "Could not create the workspace. Please try again.",
      });
    } finally {
      setBusy(false);
    }
  }

  return (
    <article className="portal-product-card">
      <div className="portal-product-card__head">
        <span className="portal-product-tile" aria-hidden="true">
          {presentation.monogram}
        </span>
        <span className="portal-product-card__category">{presentation.category}</span>
        <span className={`portal-pill ${copy.pillClass}`} role="status">
          {copy.pill}
        </span>
      </div>

      <h3>{presentation.name}</h3>
      <p className="portal-product-card__tagline">{registry?.tagline ?? presentation.tagline}</p>
      <p className="portal-product-card__desc">{registry?.description ?? presentation.description}</p>

      <p className="portal-product-card__meta">
        <span className="portal-meta-label">Product status</span> {registryStatusLabel(registry?.status)}
      </p>
      <p className="portal-product-card__note">{registry?.statusNote ?? presentation.statusNote}</p>

      {accessError ? (
        <p className="portal-inline-alert portal-inline-alert--error" role="alert">{accessError}</p>
      ) : null}

      {access && !canOpen ? (
        <p className="portal-product-card__state" role="status">{stateSentence(access)}</p>
      ) : null}

      {canOpen && productName ? (
        <p className="portal-product-card__state" role="status">
          Workspace: <strong>{productName}</strong>
          {access?.eligibleTenants?.[0]?.roleCode ? ` / ${access.eligibleTenants[0].roleCode}` : ""}
        </p>
      ) : null}

      {feedback ? (
        <p className={`portal-inline-alert portal-inline-alert--${feedback.kind}`} role={feedback.kind === "error" ? "alert" : "status"}>
          {feedback.message}
        </p>
      ) : null}

      <div className="portal-product-card__actions">
        {canOpen ? (
          <a className="button button-primary" href={productUrl} target="_blank" rel="noreferrer">
            Open Product <span className="button-arrow" aria-hidden="true">→</span>
          </a>
        ) : access?.requiredAction === "CREATE_TENANT" ? (
          <button type="button" className="button button-primary" aria-expanded={workspaceOpen} onClick={() => setWorkspaceOpen((v) => !v)} disabled={busy}>
            Create workspace
          </button>
        ) : access?.accessState === "ACCESS_REQUESTED" ? (
          <span className="button button-secondary" aria-disabled="true">Request in review</span>
        ) : access?.accessState === "INVITATION_PENDING" ? (
          <span className="button button-secondary" aria-disabled="true">Check your email for the invitation</span>
        ) : access ? (
          <Link className="button button-secondary" href="/dashboard/products">Request assistance</Link>
        ) : (
          <span className="button button-secondary" aria-disabled="true">Checking access...</span>
        )}
      </div>

      {workspaceOpen && access?.requiredAction === "CREATE_TENANT" ? (
        <form className="portal-workspace-form" onSubmit={handleCreateWorkspace}>
          <label htmlFor={`ws-${presentation.productCode}`}>Workspace name for {presentation.name}</label>
          <input id={`ws-${presentation.productCode}`} type="text" value={workspaceName} onChange={(e) => setWorkspaceName(e.target.value)} placeholder="e.g. Acme Consulting" required maxLength={255} disabled={busy} autoComplete="organization" />
          <button type="submit" className="button button-primary" disabled={busy || !workspaceName.trim()}>{busy ? "Creating..." : "Create workspace"}</button>
          <p className="form-note">Creates your {presentation.name} workspace with you as owner - the same central onboarding used by the product itself.</p>
        </form>
      ) : null}
    </article>
  );
}

function stateSentence(access: ProductAccessState): string {
  switch (access.accessState) {
    case "ACCESS_REQUESTED":
      return "Your access request is being reviewed by the Fixna team. We will contact you when access is ready.";
    case "INVITATION_PENDING":
      return "You have a pending invitation for this product. Accept it from the invitation email to open your workspace.";
    case "MEMBERSHIP_INACTIVE":
      return "Your membership for this product is inactive. Request assistance and the Fixna team will help restore access.";
    case "ENTITLEMENT_INACTIVE":
      return "Access to this product is currently inactive for your workspace. Request assistance to discuss options.";
    case "ONBOARDING_REQUIRED":
      return "You are signed in, but you do not have a workspace for this product yet. Create one to get started.";
    case "DISCOVERY_ONLY":
      return "This product is not linked to your account yet. Request assistance and the Fixna team will help you get set up.";
    default:
      return "Access to this product is not currently active for your account.";
  }
}