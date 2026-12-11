"use client";

import Link from "next/link";
import type { MouseEvent, ReactNode } from "react";

import { CONTACT_PATH, requireSessionForContact } from "@/lib/contact-access";

/**
 * Link to the contact page implementing the logged-in-only policy.
 *
 * Renders a real `<a href="/contact">` (correct for no-JS, crawlers, and
 * open-in-new-tab) but intercepts plain left-clicks: the session is probed
 * via `/api/auth/me`; with an active session navigation proceeds to
 * `/contact`, otherwise the user is sent to the login page first (with the
 * "only signed-in users can contact us" notice) and `returnTo=/contact`
 * brings them back to the form after signing in. Modified clicks
 * (ctrl/cmd/shift/middle) are left alone — the destination page itself
 * re-checks the session and shows the gate panel when logged out.
 */
export function ContactLink({
  children,
  className,
  onClick,
  ariaLabel,
}: {
  children: ReactNode;
  className?: string;
  onClick?: () => void;
  ariaLabel?: string;
}) {
  function handleClick(event: MouseEvent<HTMLAnchorElement>) {
    onClick?.();
    // Let modified clicks (new tab/window) behave natively; /contact
    // re-probes the session itself and gates logged-out visitors.
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || event.button !== 0) {
      return;
    }
    event.preventDefault();
    void requireSessionForContact().then((allowed) => {
      if (allowed) {
        window.location.assign(CONTACT_PATH);
      }
    });
  }

  return (
    <Link href={CONTACT_PATH} className={className} aria-label={ariaLabel} onClick={handleClick}>
      {children}
    </Link>
  );
}