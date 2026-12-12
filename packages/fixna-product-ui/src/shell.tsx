"use client";

/**
 * Shared Fixna product application shell (Phase 6).
 *
 * Modelled on the proven fixna-web portal shell: collapsible desktop sidebar,
 * slide-over mobile drawer (Escape / overlay close, body scroll-lock, inert
 * when closed), sticky header with theme toggle + account menu, skip-link.
 * Presentation only â€” apps pass already-resolved identity + nav; auth stays
 * with each app's existing central-session adapter (Phase 5 preserved).
 * Requires "@fixna/product-ui/styles.css" + design-system tokens to be loaded.
 */
import Link from "next/link";
import { useCallback, useEffect, useId, useRef, useState, type ReactNode } from "react";
import { usePathname } from "next/navigation";
import { BrandMark } from "@fixna/brand";
import { ThemeToggle } from "@fixna/design-system";

export interface ShellNavItem {
  href: string;
  label: string;
  icon: ReactNode;
  group?: string;
}

export interface ShellUser {
  name?: string | null;
  email?: string | null;
  /** Extra line under the email in the sidebar card (e.g. tenant name). */
  meta?: string | null;
}

export interface ProductShellProps {
  /** Product display name, e.g. "LocalBoost". */
  productName: string;
  /** Short contextual line, e.g. "Your business workspace". */
  productSub?: string;
  nav: readonly ShellNavItem[];
  user: ShellUser | null;
  /** When signed out the shell shows a Sign-in action instead of a menu. */
  showSignIn?: boolean;
  signInHref?: string;
  /** Central Fixna portal (fixna.in/dashboard) â€” the ecosystem entry point. */
  fixnaHomeHref?: string;
  logoutLabel?: string;
  onLogout?: () => void | Promise<void>;
  loggingOut?: boolean;
  headerExtra?: ReactNode;
  contentClassName?: string;
  children: ReactNode;
}

export function initialsOf(name?: string | null, email?: string | null): string {
  const source = (name ?? "").trim() || (email ?? "").trim();
  if (!source) return "?";
  const parts = source.split(/\s+/).filter(Boolean);
  if (parts.length >= 2) return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
  return source.slice(0, 2).toUpperCase();
}

export function FxAvatar({ name, email, size = "md" }: { name?: string | null; email?: string | null; size?: "sm" | "md" | "lg" }) {
  return (
    <span className={`fx-avatar${size !== "md" ? ` fx-avatar--${size}` : ""}`} aria-hidden="true">
      {initialsOf(name, email)}
    </span>
  );
}

function isCurrent(pathname: string, href: string): boolean {
  if (href === "/" || href === "/dashboard") return pathname === href;
  return pathname === href || pathname.startsWith(`${href}/`);
}

export function ProductShell({
  productName,
  productSub,
  nav,
  user,
  showSignIn = false,
  signInHref = "/login",
  fixnaHomeHref = "https://fixna.in/dashboard",
  logoutLabel = "Sign out",
  onLogout,
  loggingOut = false,
  headerExtra,
  contentClassName,
  children,
}: ProductShellProps) {
  const pathname = usePathname() ?? "/";
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const accountRef = useRef<HTMLDivElement>(null);
  const accountToggleRef = useRef<HTMLButtonElement>(null);
  const drawerId = useId();

  const currentLabel =
    [...nav].sort((a, b) => b.href.length - a.href.length).find((i) => isCurrent(pathname, i.href))?.label ?? productName;

  useEffect(() => {
    setMobileOpen(false);
    setAccountOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!mobileOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMobileOpen(false);
    };
    document.addEventListener("keydown", onKey);
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = "";
    };
  }, [mobileOpen]);

  useEffect(() => {
    if (!accountOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setAccountOpen(false);
        accountToggleRef.current?.focus();
      }
    };
    const onPointer = (e: MouseEvent) => {
      if (accountRef.current && !accountRef.current.contains(e.target as Node)) setAccountOpen(false);
    };
    document.addEventListener("keydown", onKey);
    document.addEventListener("mousedown", onPointer);
    return () => {
      document.removeEventListener("keydown", onKey);
      document.removeEventListener("mousedown", onPointer);
    };
  }, [accountOpen]);

  const handleLogout = useCallback(async () => {
    if (!onLogout || busy || loggingOut) return;
    setBusy(true);
    try {
      await onLogout();
    } finally {
      setBusy(false);
    }
  }, [onLogout, busy, loggingOut]);
  const signingOut = busy || loggingOut;

  const renderNav = (idPrefix: string) => {
    const groups: Array<{ label?: string; items: ShellNavItem[] }> = [];
    for (const item of nav) {
      const last = groups[groups.length - 1];
      if (item.group && last?.label === item.group) last.items.push(item);
      else groups.push({ label: item.group, items: [item] });
    }
    return groups.map((group, gi) => (
      <div key={`${idPrefix}-g${gi}`}>
        {group.label ? (
          <p className="fx-nav-group-label" id={`${idPrefix}-g${gi}`}>{group.label}</p>
        ) : null}
        <ul className="fx-nav-list" aria-labelledby={group.label ? `${idPrefix}-g${gi}` : undefined}>
          {group.items.map((item) => {
            const current = isCurrent(pathname, item.href);
            return (
              <li key={`${idPrefix}-${item.href}-${item.label}`}>
                <Link
                  href={item.href}
                  className="fx-nav-link"
                  aria-current={current ? "page" : undefined}
                  title={collapsed ? item.label : undefined}
                >
                  {item.icon}
                  <span className="fx-nav-label">{item.label}</span>
                </Link>
              </li>
            );
          })}
        </ul>
      </div>
    ));
  };


  const sidebarBody = (idPrefix: string) => (
    <>
      <div className="fx-sidebar-head">
        <Link className="fx-brand" href="/" aria-label={`${productName} home`}>
          <BrandMark width={34} height={34} />
          <span>
            <span className="fx-brand-wordmark">{productName}</span>
            {productSub ? <span className="fx-brand-sub">{productSub}</span> : null}
          </span>
        </Link>
        <button
          type="button"
          className="fx-icon-btn"
          aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
          aria-expanded={!collapsed}
          onClick={() => setCollapsed((v) => !v)}
        >
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d={collapsed ? "M9 5l7 7-7 7" : "M15 5l-7 7 7 7"} />
          </svg>
        </button>
      </div>
      {renderNav(idPrefix)}
      <div className="fx-sidebar-foot">
        <a className="fx-nav-link" href={fixnaHomeHref} title={collapsed ? "Fixna dashboard" : undefined}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M3 11.5 12 4l9 7.5" />
            <path d="M5.5 10v9.5h13V10" />
          </svg>
          <span className="fx-nav-label">Fixna dashboard</span>
        </a>
        {user && onLogout ? (
          <button
            type="button"
            className="fx-nav-link"
            onClick={() => void handleLogout()}
            disabled={signingOut}
            aria-busy={signingOut || undefined}
            title={collapsed ? logoutLabel : undefined}
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M9 21H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3" />
              <path d="m16 17 5-5-5-5" />
              <path d="M21 12H9" />
            </svg>
            <span className="fx-nav-label">{signingOut ? "Signing out…" : logoutLabel}</span>
          </button>
        ) : showSignIn ? (
          <Link className="fx-nav-link" href={signInHref}>
            <span className="fx-nav-label">Sign in</span>
          </Link>
        ) : null}
      </div>
    </>
  );

  return (
    <div className={`fx-shell${collapsed ? " fx-shell--collapsed" : ""}`}>
      <a className="skip-link" href="#main-content">Skip to content</a>
      <aside className="fx-sidebar" aria-label={`${productName} sidebar`}>
        {sidebarBody("side")}
        {user ? (
          <div className="fx-user-card">
            <FxAvatar name={user.name} email={user.email} />
            <span className="fx-user-text">
              <strong>{user.name ?? "Your account"}</strong>
              <small>{user.meta ?? user.email ?? ""}</small>
            </span>
          </div>
        ) : null}
      </aside>

      {mobileOpen ? (
        <div className="fx-drawer-overlay" onClick={() => setMobileOpen(false)} aria-hidden="true" />
      ) : null}
      <aside
        id={drawerId}
        className={`fx-drawer${mobileOpen ? " fx-drawer--open" : ""}`}
        aria-label={`${productName} navigation drawer`}
        inert={!mobileOpen}
      >
        {sidebarBody("drawer")}
      </aside>


      <div className="fx-main">
        <header className="fx-header">
          <button
            type="button"
            className="fx-icon-btn fx-mobile-toggle"
            aria-label={mobileOpen ? "Close navigation" : "Open navigation"}
            aria-expanded={mobileOpen}
            aria-controls={drawerId}
            onClick={() => setMobileOpen((v) => !v)}
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true">
              <path d="M4 7h16M4 12h16M4 17h16" />
            </svg>
          </button>
          <span className="fx-header-title">{currentLabel}</span>
          {productSub ? <span className="fx-header-sub">{productName} · {productSub}</span> : null}
          <div className="fx-header-actions">
            {headerExtra}
            <ThemeToggle className="theme-toggle" label="Toggle color theme" />
            {user ? (
              <div className="fx-account" ref={accountRef}>
                <button
                  ref={accountToggleRef}
                  type="button"
                  className="fx-account-toggle"
                  aria-expanded={accountOpen}
                  aria-haspopup="menu"
                  aria-label={`Account menu for ${user.name ?? "your account"}`}
                  onClick={() => setAccountOpen((v) => !v)}
                >
                  <FxAvatar name={user.name} email={user.email} size="sm" />
                  <span className="fx-account-name">{user.name ?? "Account"}</span>
                  <svg width="10" height="6" viewBox="0 0 10 6" fill="none" aria-hidden="true">
                    <path d="M1 1l4 4 4-4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
                  </svg>
                </button>
                {accountOpen ? (
                  <div className="fx-account-menu" role="menu" aria-label="Account">
                    <div className="fx-account-menu-head">
                      <FxAvatar name={user.name} email={user.email} />
                      <span>
                        <strong>{user.name ?? ""}</strong>
                        <small>{user.email ?? ""}</small>
                      </span>
                    </div>
                    <a href={fixnaHomeHref} role="menuitem">Fixna dashboard</a>
                    {onLogout ? (
                      <button type="button" role="menuitem" onClick={() => void handleLogout()} disabled={signingOut}>
                        {signingOut ? "Signing out…" : logoutLabel}
                      </button>
                    ) : null}
                  </div>
                ) : null}
              </div>
            ) : showSignIn ? (
              <Link className="button button-primary button-small" href={signInHref}>Sign in</Link>
            ) : null}
          </div>
        </header>
        <main id="main-content" tabIndex={-1} className={`fx-content${contentClassName ? ` ${contentClassName}` : ""}`}>
          {children}
        </main>
      </div>
    </div>
  );
}
