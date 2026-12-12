"use client";

/**
 * Hospitality application shell (Phase 6): shared ProductShell chrome fed by
 * the app's existing AuthProvider (central FIXNA_SESSION session). Public /
 * discovery surfaces (home, login, register, request-access) render without
 * the workspace chrome; only the operational dashboard gets the sidebar.
 */
import { type ReactNode } from "react";
import { usePathname, useRouter } from "next/navigation";
import { ProductShell, Icon, type ShellNavItem } from "@fixna/product-ui";
import { useAuth } from "@/lib/auth-context";

const navigation: ShellNavItem[] = [
  { href: "/dashboard", label: "Dashboard", icon: <Icon name="grid" />, group: "Workspace" },
];

const PUBLIC_PATHS = new Set(["/", "/login", "/register", "/request-access"]);

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, logout } = useAuth();

  if (PUBLIC_PATHS.has(pathname)) {
    return <>{children}</>;
  }

  const displayName = user
    ? `${user.firstName ?? ""} ${user.lastName ?? ""}`.trim() || user.email
    : null;

  return (
    <ProductShell
      productName="Hospitality"
      productSub="Operations workspace"
      nav={navigation}
      user={user ? { name: displayName, email: user.email } : null}
      showSignIn={!user}
      signInHref="/login"
      onLogout={async () => {
        await logout();
        router.replace("/");
      }}
    >
      {children}
    </ProductShell>
  );
}
