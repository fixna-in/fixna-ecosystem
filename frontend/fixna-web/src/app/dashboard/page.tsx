"use client";

import Link from "next/link";
import { usePortalAuth, firstNameOf, formatAccountDate } from "@/components/portal/portal-auth";
import { usePortalProducts } from "@/components/portal/use-portal-products";
import { ProductAccessCard } from "@/components/portal/product-access-card";
import { services } from "@/content/design";

export default function DashboardOverviewPage() {
  const { me, state, refresh } = usePortalAuth();
  const { entries, status: productsStatus, reload, openCount } = usePortalProducts();

  if (state === "loading") {
    return (
      <div className="portal-loading" role="status" aria-busy="true">
        <p>Loading your dashboard…</p>
      </div>
    );
  }

  if (state === "error" || !me) {
    return (
      <div className="portal-alert portal-alert--error" role="alert">
        <h2>We could not load your account</h2>
        <p>
          The sign-in service did not respond as expected. Your session may
          have expired — please try again, or sign in once more.
        </p>
        <div className="portal-alert-actions">
          <button type="button" className="button button-primary" onClick={() => void refresh()}>
            Try again
          </button>
          <Link className="button button-secondary" href="/login?returnTo=%2Fdashboard">
            Sign in again
          </Link>
        </div>
      </div>
    );
  }

  const user = me.user;
  const accessible = entries.filter((e) => e.access?.operationalAccess);
  const tenantCount = me.tenants?.length ?? 0;

  return (
    <div className="portal-page">
      <header className="portal-page-head">
        <p className="eyebrow">Fixna account</p>
        <h1>Welcome back, {firstNameOf(user.name)}</h1>
        <p className="portal-page-sub">
          Signed in as {user.email}. Member since {formatAccountDate(user.createdAt)}.
        </p>
      </header>

      <section className="portal-stats" aria-label="Account summary">
        <div className="portal-stat">
          <span className="portal-stat-value">
            {productsStatus === "loading" ? "…" : openCount}
          </span>
          <span className="portal-stat-label">Products you can open</span>
        </div>
        <div className="portal-stat">
          <span className="portal-stat-value">{tenantCount}</span>
          <span className="portal-stat-label">Workspaces on your account</span>
        </div>
        <div className="portal-stat">
          <span className="portal-stat-value">1</span>
          <span className="portal-stat-label">Fixna account (central sign-in)</span>
        </div>
      </section>

      <section aria-labelledby="dash-products-title">
        <div className="portal-section-head">
          <h2 id="dash-products-title">Your products</h2>
          <Link className="section-link" href="/dashboard/products">
            Manage product access →
          </Link>
        </div>
        {productsStatus === "loading" ? (
          <p role="status" aria-busy="true">Checking your product access…</p>
        ) : accessible.length === 0 ? (
          <div className="portal-empty">
            <h3>No products open yet</h3>
            <p>
              You do not have operational access to any Fixna product yet.
              Create a workspace or request assistance below — access is
              granted by entitlement, never automatically.
            </p>
          </div>
        ) : (
          <div className="portal-product-grid">
            {accessible.map((entry) => (
              <ProductAccessCard
                key={entry.presentation.productCode}
                view={entry}
                access={entry.access}
                accessError={entry.accessError}
                onAccessChanged={reload}
              />
            ))}
          </div>
        )}
      </section>

      <section aria-labelledby="dash-shortcuts-title">
        <h2 id="dash-shortcuts-title" className="portal-section-title">Shortcuts</h2>
        <div className="portal-shortcuts">
          <Link href="/dashboard/products" className="portal-shortcut">
            <strong>My Products</strong>
            <span>See every Fixna product and your access to each one.</span>
          </Link>
          <Link href="/dashboard/services" className="portal-shortcut">
            <strong>My Services</strong>
            <span>Explore Fixna consulting and engineering services.</span>
          </Link>
          <Link href="/dashboard/profile" className="portal-shortcut">
            <strong>My Profile</strong>
            <span>Review your account details and memberships.</span>
          </Link>
          <Link href="/dashboard/settings" className="portal-shortcut">
            <strong>Account Settings</strong>
            <span>Theme preference and active-session security.</span>
          </Link>
        </div>
      </section>

      <section aria-labelledby="dash-services-title">
        <div className="portal-section-head">
          <h2 id="dash-services-title">Services you may want</h2>
          <Link className="section-link" href="/dashboard/services">
            All services →
          </Link>
        </div>
        <ul className="portal-service-list">
          {services.slice(0, 3).map((service) => (
            <li key={service.id}>
              <Link href={`/what-we-do#${service.id}`}>
                <strong>{service.title}</strong>
                <span>{service.description}</span>
              </Link>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
