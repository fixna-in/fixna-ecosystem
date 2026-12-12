"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/lib/auth-context";
import { toApiError } from "@/lib/api-client";
import { useState } from "react";
import { BrandMarkIcon } from "@/brand/brand-mark-icon";
import { ThemeToggle } from "@fixna/design-system";
import { ProductShell, Icon, type ShellNavItem } from "@fixna/product-ui";

const navigation: ShellNavItem[] = [
  { href: "/clients", label: "Clients", icon: <Icon name="users" />, group: "Workspace" },
  { href: "/projects", label: "Projects", icon: <Icon name="building" />, group: "Workspace" },
  { href: "/meetings", label: "Meetings", icon: <Icon name="calendar" />, group: "Workspace" },
  { href: "/proposals", label: "Proposals", icon: <Icon name="file" />, group: "Workspace" },
  { href: "/invoices", label: "Invoices", icon: <Icon name="receipt" />, group: "Workspace" },
  { href: "/website", label: "Website", icon: <Icon name="globe" />, group: "Manage" },
  { href: "/website-audits", label: "Website audits", icon: <Icon name="search" />, group: "Manage" },
  { href: "/ai", label: "AI Assistant", icon: <Icon name="spark" />, group: "Manage" },
];

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { session, initialized, logout } = useAuth();
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const publicPage =
    ["/", "/login", "/register", "/portal"].includes(pathname) || pathname.startsWith("/site/");

  if (publicPage) {
    return (
      <>
        <a className="skip-link" href="#main-content">Skip to content</a>
        <header className="public-header">
          <Link className="brand" href="/" aria-label="FIXNA TECH home">
            <BrandMarkIcon width={38} height={38} />
            <span className="brand-wordmark">FIXNA<span>TECH</span></span>
          </Link>
          <nav aria-label="Public navigation">
            <Link href="/portal">Client portal</Link>
            <Link href="/login">Sign in</Link>
            <Link href="/register" className="header-cta">Create account</Link>
            <ThemeToggle className="theme-toggle" label="Toggle color theme" />
          </nav>
        </header>
        <main id="main-content" tabIndex={-1} className="public-content">{children}</main>
        <footer className="public-footer">
          <span>© {new Date().getFullYear()} FIXNA TECH</span>
          <span>Enterprise Architecture • Kafka • Spring Boot • GenAI</span>
        </footer>
      </>
    );
  }

  const displayName = session
    ? [session.firstName, session.lastName].filter(Boolean).join(" ").trim() || session.email
    : null;

  return (
    <ProductShell
      productName="Consulting"
      productSub="Consultant workspace"
      nav={navigation}
      user={session ? { name: displayName, email: session.email } : null}
      showSignIn={!session}
      signInHref="/login"
      loggingOut={busy}
      onLogout={async () => {
        setBusy(true);
        setError(null);
        try {
          await logout();
          router.push("/login");
        } catch (err) {
          setError(toApiError(err).message);
          throw err;
        } finally {
          setBusy(false);
        }
      }}
      contentClassName="consulting-content"
    >
      <div className="consulting-workspace">
        {!session && initialized ? <p className="muted">Sign in to manage clients.</p> : null}
        {error ? <p className="sidebar-error" role="alert">{error}</p> : null}
        {children}
      </div>
    </ProductShell>
  );
}
