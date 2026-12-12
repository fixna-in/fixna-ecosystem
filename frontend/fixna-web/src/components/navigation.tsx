"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { usePathname } from "next/navigation";
import { navigation } from "@/content/navigation";
import { products } from "@/content/products";
import { FixnaBrandMark } from "@/components/brand-mark";
import { ThemeToggle } from "@fixna/design-system";
import { ContactLink } from "@/components/contact-link";
import { StatusBadge, shortProductName } from "@/components/product-card";
import { getSessionCached, invalidateSessionCache } from "@/lib/contact-access";
import { apiAuthClient, type AuthUser } from "@/lib/auth-client";
import { initialsOf } from "@/components/portal/portal-auth";
import { LOGIN_PATH, SIGNED_OUT_MESSAGE } from "@/lib/auth-redirects";

function isCurrent(pathname: string, href: string) {
  if (href === "/") return pathname === "/";
  return pathname === href || pathname.startsWith(`${href}/`);
}

export function Header() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const [productsOpen, setProductsOpen] = useState(false);
  const [user, setUser] = useState<AuthUser | null>(null);
  const [accountOpen, setAccountOpen] = useState(false);
  const pathname = usePathname() ?? "/";
  const productsRef = useRef<HTMLDivElement>(null);
  const toggleRef = useRef<HTMLButtonElement>(null);
  const accountRef = useRef<HTMLDivElement>(null);
  const accountToggleRef = useRef<HTMLButtonElement>(null);

  // Session-aware header: signed-out visitors keep Login / Sign Up;
  // signed-in users get Dashboard + an account menu (central logout).
  useEffect(() => {
    let cancelled = false;
    void getSessionCached().then((sessionUser) => {
      if (!cancelled) setUser(sessionUser);
    });
    const channel =
      typeof BroadcastChannel !== "undefined" ? new BroadcastChannel("fixna-auth") : null;
    if (channel) {
      channel.onmessage = () => setUser(null);
    }
    return () => {
      cancelled = true;
      channel?.close();
    };
  }, [pathname]);

  useEffect(() => {
    setProductsOpen(false);
    setMobileOpen(false);
    setAccountOpen(false);
  }, [pathname]);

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

  async function handleHeaderLogout() {
    setAccountOpen(false);
    await apiAuthClient.signOut();
    invalidateSessionCache();
    setUser(null);
    window.location.assign(`${LOGIN_PATH}?message=${SIGNED_OUT_MESSAGE}`);
  }

  useEffect(() => {
    if (!productsOpen) return;
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setProductsOpen(false);
        // Disclosure pattern: return focus to the toggle instead of
        // dropping it on <body> when the menu unmounts.
        toggleRef.current?.focus();
      }
    }
    function onPointerDown(event: MouseEvent) {
      if (productsRef.current && !productsRef.current.contains(event.target as Node)) {
        setProductsOpen(false);
      }
    }
    document.addEventListener("keydown", onKeyDown);
    document.addEventListener("mousedown", onPointerDown);
    return () => {
      document.removeEventListener("keydown", onKeyDown);
      document.removeEventListener("mousedown", onPointerDown);
    };
  }, [productsOpen]);

  const productsCurrent = isCurrent(pathname, "/products");

  return (
    <header className="site-header">
      <div className="container header-inner">
        <Link className="brand" href="/" aria-label="Fixna home" onClick={() => setMobileOpen(false)}>
          <FixnaBrandMark width={34} height={34} />
          <span className="brand-wordmark" aria-hidden="true">
            <span>FIXNA TECH</span>
          </span>
        </Link>

        <nav className="main-nav" aria-label="Primary navigation">
          {navigation.map((item) =>
            item.href === "/products" ? (
              <div className="nav-item" key={item.href} ref={productsRef}>
                <button
                  ref={toggleRef}
                  type="button"
                  className="nav-item__toggle"
                  aria-expanded={productsOpen}
                  aria-current={productsCurrent ? "page" : undefined}
                  onClick={() => setProductsOpen((open) => !open)}
                >
                  {item.label}
                  <svg className="nav-caret" width="10" height="6" viewBox="0 0 10 6" fill="none" aria-hidden="true">
                    <path d="M1 1l4 4 4-4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
                  </svg>
                </button>
                {productsOpen ? (
                  <div className="nav-dropdown">
                    {products.map((product) => (
                      <Link
                        key={product.id}
                        href={product.url ?? "/products"}
                        target={product.url ? "_blank" : undefined}
                        rel={product.url ? "noreferrer" : undefined}
                        onClick={() => setProductsOpen(false)}
                      >
                        <span className="nav-dropdown__name">
                          {shortProductName(product.name)} <StatusBadge status={product.status} />
                        </span>
                        <span className="nav-dropdown__category">{product.category}</span>
                      </Link>
                    ))}
                    <Link href="/products" onClick={() => setProductsOpen(false)}>
                      <span className="nav-dropdown__name">All products →</span>
                      <span className="nav-dropdown__category">Compare the full Fixna ecosystem</span>
                    </Link>
                  </div>
                ) : null}
              </div>
            ) : item.href === "/contact" ? (
              <ContactLink key={item.href}>{item.label}</ContactLink>
            ) : (
              <Link key={item.href} href={item.href} aria-current={isCurrent(pathname, item.href) ? "page" : undefined}>
                {item.label}
              </Link>
            ),
          )}
          {user ? (
            <>
              <Link className="button button-primary nav-cta" href="/dashboard">Dashboard</Link>
              <div className="portal-account nav-account" ref={accountRef}>
                <button
                  ref={accountToggleRef}
                  type="button"
                  className="portal-account-toggle"
                  aria-expanded={accountOpen}
                  aria-haspopup="menu"
                  aria-label={`Account menu for ${user.name}`}
                  onClick={() => setAccountOpen((open) => !open)}
                >
                  <span className="portal-avatar portal-avatar--sm" aria-hidden="true">{initialsOf(user.name, user.email)}</span>
                  <span className="portal-account-name">{user.name}</span>
                  <svg className="portal-account-caret" width="10" height="6" viewBox="0 0 10 6" fill="none" aria-hidden="true">
                    <path d="M1 1l4 4 4-4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
                  </svg>
                </button>
                {accountOpen ? (
                  <div className="portal-account-menu" role="menu" aria-label="Account">
                    <div className="portal-account-menu-head">
                      <span className="portal-avatar" aria-hidden="true">{initialsOf(user.name, user.email)}</span>
                      <span>
                        <strong>{user.name}</strong>
                        <small>{user.email}</small>
                      </span>
                    </div>
                    <Link href="/dashboard" role="menuitem" onClick={() => setAccountOpen(false)}>Dashboard</Link>
                    <Link href="/dashboard/profile" role="menuitem" onClick={() => setAccountOpen(false)}>My Profile</Link>
                    <Link href="/dashboard/settings" role="menuitem" onClick={() => setAccountOpen(false)}>Account Settings</Link>
                    <button type="button" role="menuitem" className="portal-account-menu-logout" onClick={() => void handleHeaderLogout()}>
                      Logout
                    </button>
                  </div>
                ) : null}
              </div>
            </>
          ) : (
            <>
              <Link className="button button-secondary nav-login nav-cta" href="/login" aria-current={isCurrent(pathname, "/login") ? "page" : undefined}>Login</Link>
              <Link className="button button-primary nav-signup nav-cta" href="/signup" aria-current={isCurrent(pathname, "/signup") ? "page" : undefined}>Sign Up</Link>
            </>
          )}
          <ThemeToggle className="theme-toggle" label="Toggle color theme" />
        </nav>

        <button
          type="button"
          className="mobile-menu-button"
          aria-label={mobileOpen ? "Close menu" : "Open menu"}
          aria-expanded={mobileOpen}
          aria-controls="mobile-navigation"
          onClick={() => setMobileOpen((open) => !open)}
        >
          <span />
          <span />
          <span />
        </button>
      </div>

      {mobileOpen && (
        <nav className="mobile-nav" id="mobile-navigation" aria-label="Mobile navigation">
          {navigation.map((item) =>
            item.href === "/contact" ? (
              <ContactLink key={item.href} onClick={() => setMobileOpen(false)}>
                {item.label}
              </ContactLink>
            ) : (
              <Link key={item.href} href={item.href} aria-current={isCurrent(pathname, item.href) ? "page" : undefined} onClick={() => setMobileOpen(false)}>
                {item.label}
              </Link>
            ),
          )}
          <div className="mobile-auth-buttons">
            {user ? (
              <>
                <Link className="button button-primary mobile-login" href="/dashboard" onClick={() => setMobileOpen(false)}>
                  Dashboard
                </Link>
                <button
                  type="button"
                  className="button button-secondary mobile-signup"
                  onClick={() => void handleHeaderLogout()}
                >
                  Logout
                </button>
              </>
            ) : (
              <>
                <Link className="button button-secondary mobile-login" href="/login" onClick={() => setMobileOpen(false)}>
                  Login
                </Link>
                <Link className="button button-primary mobile-signup" href="/signup" onClick={() => setMobileOpen(false)}>
                  Sign Up
                </Link>
              </>
            )}
          </div>
          <ThemeToggle className="theme-toggle" label="Toggle color theme" />
          <div className="mobile-products">
            <p>Products</p>
            {products.map((product) => (
              <Link
                key={product.id}
                className="mobile-product-row"
                href={product.url ?? "/products"}
                target={product.url ? "_blank" : undefined}
                rel={product.url ? "noreferrer" : undefined}
                onClick={() => setMobileOpen(false)}
              >
                <span>{shortProductName(product.name)}</span>
                <small>{product.category}</small>
                <StatusBadge status={product.status} />
              </Link>
            ))}
            <Link href="/products" onClick={() => setMobileOpen(false)}>
              All products <span aria-hidden="true">→</span>
            </Link>
          </div>
        </nav>
      )}
    </header>
  );
}

