"use client";

import Link from "next/link";
import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { usePathname } from "next/navigation";
import { ThemeToggle } from "@fixna/design-system";
import { FixnaBrandMark } from "@/components/brand-mark";
import { usePortalAuth, initialsOf } from "./portal-auth";

const NAV_ITEMS = [
  { href: "/dashboard", label: "Dashboard", icon: "grid" },
  { href: "/dashboard/products", label: "My Products", icon: "box" },
  { href: "/dashboard/services", label: "My Services", icon: "spark" },
  { href: "/dashboard/profile", label: "My Profile", icon: "user" },
  { href: "/dashboard/settings", label: "Account Settings", icon: "gear" },
] as const;

type NavIcon = (typeof NAV_ITEMS)[number]["icon"];

function NavGlyph({ icon }: { icon: NavIcon }) {
  const common = {
    width: 18,
    height: 18,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.8,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    "aria-hidden": true,
  };
  switch (icon) {
    case "grid":
      return (
        <svg {...common}>
          <rect x="3" y="3" width="7" height="7" rx="1.5" />
          <rect x="14" y="3" width="7" height="7" rx="1.5" />
          <rect x="3" y="14" width="7" height="7" rx="1.5" />
          <rect x="14" y="14" width="7" height="7" rx="1.5" />
        </svg>
      );
    case "box":
      return (
        <svg {...common}>
          <path d="M12 2.5 21 7v10l-9 4.5L3 17V7l9-4.5Z" />
          <path d="M3 7l9 4.5L21 7" />
          <path d="M12 11.5V21.5" />
        </svg>
      );
    case "spark":
      return (
        <svg {...common}>
          <path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Z" />
          <path d="M19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9L19 15Z" />
        </svg>
      );
    case "user":
      return (
        <svg {...common}>
          <circle cx="12" cy="8" r="3.6" />
          <path d="M5 20c1.4-3.2 4-4.8 7-4.8s5.6 1.6 7 4.8" />
        </svg>
      );
    case "gear":
      return (
        <svg {...common}>
          <circle cx="12" cy="12" r="3.2" />
          <path d="M12 2.8v3M12 18.2v3M2.8 12h3M18.2 12h3M5.5 5.5l2.1 2.1M16.4 16.4l2.1 2.1M18.5 5.5l-2.1 2.1M7.6 16.4l-2.1 2.1" />
        </svg>
      );
  }
}

function isNavCurrent(pathname: string, href: string): boolean {
  if (href === "/dashboard") return pathname === "/dashboard";
  return pathname === href || pathname.startsWith(`${href}/`);
}

function Avatar({ name, email, size = "md" }: { name?: string; email?: string; size?: "sm" | "md" | "lg" }) {
  return (
    <span className={`portal-avatar portal-avatar--${size}`} aria-hidden="true">
      {initialsOf(name, email)}
    </span>
  );
}

/**
 * Authenticated portal shell: collapsible sidebar (desktop), slide-over
 * drawer (mobile), sticky header with identity + account dropdown.
 * Logout is offered in both the sidebar and the dropdown and always goes
 * through the central `usePortalAuth().logout()` (server-side revocation).
 */
export function PortalShell({ children }: { children: ReactNode }) {
  const { me, logout } = usePortalAuth();
  const pathname = usePathname() ?? "/dashboard";
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const accountRef = useRef<HTMLDivElement>(null);
  const accountToggleRef = useRef<HTMLButtonElement>(null);

  const user = me?.user;

  useEffect(() => {
    setMobileOpen(false);
    setAccountOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!mobileOpen) return;
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") setMobileOpen(false);
    }
    document.addEventListener("keydown", onKeyDown);
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKeyDown);
      document.body.style.overflow = "";
    };
  }, [mobileOpen]);

  useEffect(() => {
    if (!accountOpen) return;
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setAccountOpen(false);
        accountToggleRef.current?.focus();
      }
    }
    function onPointerDown(event: MouseEvent) {
      if (accountRef.current && !accountRef.current.contains(event.target as Node)) {
        setAccountOpen(false);
      }
    }
    document.addEventListener("keydown", onKeyDown);
    document.addEventListener("mousedown", onPointerDown);
    return () => {
      document.removeEventListener("keydown", onKeyDown);
      document.removeEventListener("mousedown", onPointerDown);
    };
  }, [accountOpen]);

  const handleLogout = useCallback(async () => {
    if (loggingOut) return;
    setLoggingOut(true);
    try {
      await logout();
    } catch {
      // signOut() is best-effort server-side; the redirect in logout() still runs.
      setLoggingOut(false);
    }
  }, [logout, loggingOut]);
  const navList = (idPrefix: string) => (
    <nav aria-label="Portal">
      <ul className="portal-nav-list">
        {NAV_ITEMS.map((item) => {
          const current = isNavCurrent(pathname, item.href);
          return (
            <li key={`${idPrefix}-${item.href}`}>
              <Link
                href={item.href}
                className="portal-nav-link"
                aria-current={current ? "page" : undefined}
                title={collapsed ? item.label : undefined}
              >
                <NavGlyph icon={item.icon} />
                <span className="portal-nav-label">{item.label}</span>
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );

  const sidebarBody = (
    <>
      <div className="portal-sidebar-head">
        <Link className="brand" href="/dashboard" aria-label="Fixna dashboard home">
          <FixnaBrandMark width={32} height={32} />
          <span className="brand-wordmark portal-brand-wordmark">FIXNA TECH</span>
        </Link>
        <button
          type="button"
          className="portal-icon-button portal-collapse-button"
          aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
          aria-expanded={!collapsed}
          onClick={() => setCollapsed((v) => !v)}
        >
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d={collapsed ? "M9 5l7 7-7 7" : "M15 5l-7 7 7 7"} />
          </svg>
        </button>
      </div>

      <div className="portal-sidebar-user">
        <Avatar name={user?.name} email={user?.email} />
        <span className="portal-sidebar-user-text">
          <strong>{user?.name ?? "Your account"}</strong>
          <small>{user?.email ?? ""}</small>
        </span>
      </div>

      {navList("side")}

      <div className="portal-sidebar-foot">
        <Link href="/" className="portal-nav-link" title={collapsed ? "Back to website" : undefined}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M3 11.5 12 4l9 7.5" />
            <path d="M5.5 10v9.5h13V10" />
          </svg>
          <span className="portal-nav-label">Back to website</span>
        </Link>
        <button
          type="button"
          className="portal-nav-link portal-nav-link--action"
          onClick={() => void handleLogout()}
          disabled={loggingOut}
          aria-busy={loggingOut || undefined}
          title={collapsed ? "Logout" : undefined}
        >
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M9 21H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3" />
            <path d="m16 17 5-5-5-5" />
            <path d="M21 12H9" />
          </svg>
          <span className="portal-nav-label">{loggingOut ? "Signing out..." : "Logout"}</span>
        </button>
      </div>
    </>
  );

  return (
    <div className={`portal-shell${collapsed ? " portal-shell--collapsed" : ""}`}>
      <aside className="portal-sidebar" aria-label="Portal sidebar">
        {sidebarBody}
      </aside>

      {mobileOpen ? (
        <div className="portal-drawer-overlay" onClick={() => setMobileOpen(false)} aria-hidden="true" />
      ) : null}
      <aside
        className={`portal-drawer${mobileOpen ? " portal-drawer--open" : ""}`}
        aria-label="Portal navigation drawer"
        inert={!mobileOpen}
      >
        {sidebarBody}
      </aside>

      <div className="portal-main">
        <header className="portal-header">
          <button
            type="button"
            className="portal-icon-button portal-mobile-toggle"
            aria-label={mobileOpen ? "Close navigation" : "Open navigation"}
            aria-expanded={mobileOpen}
            aria-controls={undefined}
            onClick={() => setMobileOpen((v) => !v)}
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true">
              <path d="M4 7h16M4 12h16M4 17h16" />
            </svg>
          </button>
          <span className="portal-header-title">Dashboard</span>
          <div className="portal-header-actions">
            <ThemeToggle className="theme-toggle" label="Toggle color theme" />
            <div className="portal-account" ref={accountRef}>
              <button
                ref={accountToggleRef}
                type="button"
                className="portal-account-toggle"
                aria-expanded={accountOpen}
                aria-haspopup="menu"
                aria-label={`Account menu for ${user?.name ?? "your account"}`}
                onClick={() => setAccountOpen((v) => !v)}
              >
                <Avatar name={user?.name} email={user?.email} size="sm" />
                <span className="portal-account-name">{user?.name ?? "Account"}</span>
                <svg className="portal-account-caret" width="10" height="6" viewBox="0 0 10 6" fill="none" aria-hidden="true">
                  <path d="M1 1l4 4 4-4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
                </svg>
              </button>
              {accountOpen ? (
                <div className="portal-account-menu" role="menu" aria-label="Account">
                  <div className="portal-account-menu-head">
                    <Avatar name={user?.name} email={user?.email} />
                    <span>
                      <strong>{user?.name ?? ""}</strong>
                      <small>{user?.email ?? ""}</small>
                    </span>
                  </div>
                  <Link href="/dashboard" role="menuitem" onClick={() => setAccountOpen(false)}>Dashboard</Link>
                  <Link href="/dashboard/profile" role="menuitem" onClick={() => setAccountOpen(false)}>My Profile</Link>
                  <Link href="/dashboard/settings" role="menuitem" onClick={() => setAccountOpen(false)}>Account Settings</Link>
                  <button
                    type="button"
                    role="menuitem"
                    className="portal-account-menu-logout"
                    onClick={() => void handleLogout()}
                    disabled={loggingOut}
                  >
                    {loggingOut ? "Signing out..." : "Logout"}
                  </button>
                </div>
              ) : null}
            </div>
          </div>
        </header>
        <main id="portal-main" className="portal-content">
          {children}
        </main>
      </div>
    </div>
  );
}
