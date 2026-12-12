"use client";

import type { ReactNode } from "react";
import { usePathname } from "next/navigation";
import { Footer } from "@/components/footer";
import { Header } from "@/components/navigation";

/**
 * Root shell switch: the public website gets the marketing header/footer;
 * the authenticated portal (`/dashboard/**`) renders its own shell
 * (sidebar + portal header) from `app/dashboard/layout.tsx`, so the two
 * experiences never nest. Fonts/theme/SEO metadata stay in the root layout.
 */
export function PageShell({ children }: { children: ReactNode }) {
  const pathname = usePathname() ?? "/";
  const inPortal = pathname === "/dashboard" || pathname.startsWith("/dashboard/");

  if (inPortal) {
    return (
      <div className="portal-root">
        <a className="skip-link" href="#portal-main">Skip to content</a>
        {children}
      </div>
    );
  }

  return (
    <div className="site-shell">
      <a className="skip-link" href="#main-content">Skip to content</a>
      <Header />
      <main id="main-content">{children}</main>
      <Footer />
    </div>
  );
}
