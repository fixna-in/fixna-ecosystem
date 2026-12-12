import type { ReactNode } from "react";
import Link from "next/link";
import { GoogleIcon } from "@/components/google-icon";
import { FixnaBrandMark } from "@/components/brand-mark";
import { products } from "@/content/products";
import { StatusBadge, shortProductName } from "@/components/product-card";

/**
 * Shared split-screen auth layout for /login and /signup (V2).
 *
 * Left: Fixna brand panel with the product ecosystem and honest status.
 * Right: page-specific content (Google button, divider, email form).
 * Below 1024px the brand panel compresses to a slim header strip.
 * The site header/footer come from PageShell (layout.tsx); all auth logic
 * (Google OAuth, returnTo, validation) lives in the login/signup pages
 * and is unchanged — this component is presentation only.
 */
export function AuthShell({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: ReactNode;
}) {
  return (
    // PageShell already provides the landmark <main id="main-content">;
    // a nested <main> here is invalid HTML and (with overflow:clip) clipped
    // the card under the sticky header — use a div instead.
    <div className="auth-main container">
      <div className="auth-layout auth-card">
        <div className="auth-brand-panel">
          <Link href="/" className="brand" aria-label="FIXNA TECH home">
            <FixnaBrandMark width={34} height={34} />
            <span className="brand-wordmark" aria-hidden="true">FIXNA TECH</span>
          </Link>
          <div>
            <h2>
              One account for the <span className="accent-word">Fixna ecosystem</span>.
            </h2>
            <p>
              Products, consulting, and your Fixna workspace — behind a
              single sign-in, with every capability labelled by its real
              status before you commit.
            </p>
            <ul className="auth-brand-panel__list" aria-label="Fixna products and status">
              {products.map((product) => (
                <li key={product.id}>
                  <span>{shortProductName(product.name)}</span>
                  <StatusBadge status={product.status} />
                </li>
              ))}
            </ul>
          </div>
        </div>

        <div className="auth-form-panel">
          <h1 className="auth-heading">{title}</h1>
          <p className="auth-sub">{subtitle}</p>
          {children}
        </div>
      </div>
    </div>
  );
}

/** Quiet contextual info line (contact-gate notice) — not a warning box. */
export function AuthNotice({ children }: { children: ReactNode }) {
  return (
    <p className="auth-notice" role="status">
      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" aria-hidden="true">
        <circle cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="1.8" />
        <path d="M12 11v5" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
        <circle cx="12" cy="8" r="1" fill="currentColor" />
      </svg>
      <span>{children}</span>
    </p>
  );
}

/** Full-width "Continue with Google" button with the multicolour G mark. */
export function GoogleSignInButton({
  label = "Continue with Google",
  disabled = false,
  loading = false,
  onClick,
}: {
  label?: string;
  disabled?: boolean;
  loading?: boolean;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      className="oauth-button"
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      onClick={onClick}
    >
      <GoogleIcon />
      <span>{loading ? "Connecting to Google…" : label}</span>
    </button>
  );
}
