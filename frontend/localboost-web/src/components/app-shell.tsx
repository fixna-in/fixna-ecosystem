"use client";

import type { ReactNode } from "react";
import { useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useQueryClient } from "@tanstack/react-query";
import { useAuth } from "@/lib/auth-context";
import { Brand } from "./ui";
import { ThemeToggle } from "@fixna/design-system";
import { ProductShell, Icon, type ShellNavItem } from "@fixna/product-ui";
import { toApiError } from "@/lib/api-client";

const navigation: ShellNavItem[] = [
  { href: "/dashboard", label: "Overview", icon: <Icon name="grid" />, group: "Workspace" },
  { href: "/businesses", label: "Businesses", icon: <Icon name="building" />, group: "Workspace" },
  { href: "/campaigns", label: "Campaigns", icon: <Icon name="target" />, group: "Workspace" },
  { href: "/leads", label: "Leads", icon: <Icon name="users" />, group: "Workspace" },
];

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { session, initialized, logout } = useAuth();
  const router = useRouter();
  const queryClient = useQueryClient();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const publicPage = ["/", "/login", "/register"].includes(pathname);

  if (publicPage) return <>
    <a className="skip-link" href="#main-content">Skip to content</a>
    <header className="public-header"><Brand /><nav aria-label="Primary"><Link href="/dashboard">Workspace</Link><Link href="/login">Sign in</Link><Link className="header-cta" href="/register">Get started <span aria-hidden="true">↗</span></Link><ThemeToggle className="theme-toggle" label="Toggle color theme" /></nav></header>
    <main id="main-content" tabIndex={-1} className="public-content">{children}</main>
    <footer className="public-footer"><span>© {new Date().getFullYear()} Fixna · LocalBoost</span><span>Built for local ambition.</span></footer>
  </>;

  const displayName = session
    ? [session.firstName, session.lastName].filter(Boolean).join(" ").trim() || session.email
    : null;

  return (
    <ProductShell
      productName="LocalBoost"
      productSub="Your business workspace"
      nav={navigation}
      user={session ? { name: displayName, email: session.email } : null}
      showSignIn={!session && initialized}
      signInHref="/login"
      loggingOut={busy}
      headerExtra={
        <Link className="button button-primary button-small" href="/campaigns/new" aria-label="Create campaign">
          <Icon name="plus" size={16} /> <span className="fx-header-cta-label">Create campaign</span>
        </Link>
      }
      onLogout={async () => {
        setBusy(true);
        setError(null);
        try {
          await logout();
          await queryClient.cancelQueries();
          queryClient.clear();
          router.push("/login");
        } catch (err) {
          setError(toApiError(err).message);
          throw err;
        } finally {
          setBusy(false);
        }
      }}
    >
      <div className="lb-workspace">
        <p className="lb-control-note">
          <span className="eyebrow">You’re in control</span>
          <span>AI recommends. You make the decisions — review and approve every campaign before launch.</span>
        </p>
        {error ? <p role="alert">{error}</p> : null}
        {children}
      </div>
    </ProductShell>
  );
}
