import type { ReactNode } from "react";
import Link from "next/link";
import { GoogleIcon } from "@/components/google-icon";

/**
 * Fixna mark used on the auth pages. Kept inline (rather than @fixna/brand)
 * because the shared BrandMark glyph is white and would be invisible on the
 * light card surface; this dark rounded-square mark reads on both themes.
 */
function FixnaAuthMark() {
  return (
    <svg width="28" height="28" viewBox="0 0 32 32" fill="none" aria-hidden="true" focusable="false">
      <rect width="32" height="32" rx="7.5" fill="#1c1917" />
      <rect x="13.6" y="7.8" width="5" height="16.4" rx="2.4" fill="#fbfaf9" />
      <rect x="17.4" y="7.8" width="6.8" height="4.7" rx="2.3" fill="#fbfaf9" />
      <rect x="17.4" y="14.45" width="4.4" height="4.7" rx="2.2" fill="#fbfaf9" />
      <circle cx="23.6" cy="22.2" r="2.3" fill="#e07050" />
    </svg>
  );
}

/**
 * Shared centered auth card for /login and /signup: brand mark, centered
 * heading + subtext, then page-specific content (Google button, divider,
 * email form). The site header/footer come from PageShell (layout.tsx).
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
    <main className="auth-main container">
      <div className="auth-card">
        <Link href="/" className="auth-brand" aria-label="Fixna home">
          <FixnaAuthMark />
          <span className="brand-wordmark">Fixna</span>
        </Link>
        <h1 className="auth-heading">{title}</h1>
        <p className="auth-sub">{subtitle}</p>
        {children}
      </div>
    </main>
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
