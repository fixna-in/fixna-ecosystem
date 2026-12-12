"use client";

import Link from "next/link";
import {
  usePortalAuth,
  initialsOf,
  formatAccountDate,
} from "@/components/portal/portal-auth";

/**
 * My Profile (portal) — read-only view of the real central identity.
 *
 * The backend exposes name/email/createdAt via `/me`; there is no
 * profile-update or avatar endpoint, so nothing here is editable and no
 * internal ids or security data are shown. Workspace memberships and
 * per-product roles come from the same `/me` payload.
 */
export default function DashboardProfilePage() {
  const { me, state } = usePortalAuth();

  if (state === "loading") {
    return (
      <div className="portal-loading" role="status" aria-busy="true">
        <p>Loading your profile…</p>
      </div>
    );
  }

  if (!me) {
    return (
      <div className="portal-alert portal-alert--error" role="alert">
        <h2>Profile unavailable</h2>
        <p>Your session could not be loaded. Please sign in again.</p>
        <Link className="button button-primary" href="/login?returnTo=%2Fdashboard%2Fprofile">
          Sign in
        </Link>
      </div>
    );
  }

  const user = me.user;
  const tenants = me.tenants ?? [];
  const productAccess = me.productAccess ?? [];

  return (
    <div className="portal-page">
      <header className="portal-page-head">
        <p className="eyebrow">My Profile</p>
        <h1>Profile</h1>
        <p className="portal-page-sub">
          Your Fixna account identity, as held by the central sign-in service.
        </p>
      </header>

      <section className="portal-panel portal-profile-card" aria-labelledby="profile-details-title">
        <div className="portal-profile-identity">
          <span className="portal-avatar portal-avatar--lg" aria-hidden="true">
            {initialsOf(user.name, user.email)}
          </span>
          <div>
            <h2 id="profile-details-title">{user.name}</h2>
            <p>{user.email}</p>
          </div>
        </div>

        <dl className="portal-definition-list">
          <div>
            <dt>Name</dt>
            <dd>{user.name}</dd>
          </div>
          <div>
            <dt>Email</dt>
            <dd>{user.email}</dd>
          </div>
          <div>
            <dt>Account created</dt>
            <dd>{formatAccountDate(user.createdAt)}</dd>
          </div>
          <div>
            <dt>Sign-in</dt>
            <dd>Fixna account (email or Google)</dd>
          </div>
        </dl>
        <p className="form-note">
          Profile details are managed by Fixna central sign-in. To correct
          your name or email, contact the Fixna team —{" "}
          <Link href="/contact" className="text-link">open the contact form</Link>.
        </p>
      </section>

      <section className="portal-panel" aria-labelledby="profile-workspaces-title">
        <h2 id="profile-workspaces-title">Workspaces</h2>
        {tenants.length === 0 ? (
          <p className="portal-panel-sub">
            You do not belong to any workspace yet. Create one from{" "}
            <Link href="/dashboard/products" className="text-link">My Products</Link> when
            a product offers workspace creation.
          </p>
        ) : (
          <ul className="portal-tenant-list">
            {tenants.map((tenant) => (
              <li key={tenant.tenantId}>
                <span>
                  <strong>{tenant.tenantName}</strong>
                  <small>{tenant.tenantCode} · {tenant.status}</small>
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="portal-panel" aria-labelledby="profile-access-title">
        <h2 id="profile-access-title">Product roles on this account</h2>
        {productAccess.length === 0 ? (
          <p className="portal-panel-sub">
            No product roles are attached to this account yet. Entitlements
            appear here once a workspace grants them — see{" "}
            <Link href="/dashboard/products" className="text-link">My Products</Link>.
          </p>
        ) : (
          <ul className="portal-tenant-list">
            {productAccess.map((access) => (
              <li key={`${access.tenantId}-${access.productCode}`}>
                <span>
                  <strong>{access.productCode}</strong>
                  <small>
                    {access.roleCode ?? "Member"} ·{" "}
                    {access.entitled ? "Entitled" : "Not currently entitled"}
                  </small>
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
