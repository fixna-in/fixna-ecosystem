import type { ReactNode } from "react";
import Link from "next/link";
import { GoogleIcon } from "@/components/google-icon";
import { FixnaBrandMark } from "@/components/brand-mark";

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
    // PageShell already provides the landmark <main id="main-content">;
    // a nested <main> here is invalid HTML and (with overflow:clip) clipped
    // the card under the sticky header — use a div instead.
    <div className="auth-main container">
      <div className="auth-card">
        <Link href="/" className="auth-brand" aria-label="FIXNA TECH home">
          <FixnaBrandMark width={36} height={36} />
          <span className="brand-wordmark">FIXNA TECH</span>
        </Link>
        <h1 className="auth-heading">{title}</h1>
        <p className="auth-sub">{subtitle}</p>
        {children}
      </div>
    </div>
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
