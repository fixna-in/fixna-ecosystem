"use client";

/**
 * Invoice Assistant application shell (Phase 6): shared ProductShell chrome
 * fed by the app's existing central-session probe (FIXNA_SESSION cookie via
 * @fixna/auth-client — same probe the pages already used for route guards).
 * Login renders without the workspace chrome; sign-out stays global.
 */
import { useCallback, useEffect, useState, type ReactNode } from "react";
import { usePathname, useRouter } from "next/navigation";
import { watchAuthState } from "@fixna/auth-client";
import { ProductShell, Icon, type ShellNavItem } from "@fixna/product-ui";
import { API_BASE } from "@/lib/api-client";
import { createCentralAuthClient, globalLogout } from "@/lib/sso";

const navigation: ShellNavItem[] = [
  { href: "/", label: "Documents", icon: <Icon name="receipt" />, group: "Workspace" },
];

interface SessionUser {
  name: string | null;
  email: string | null;
}

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [user, setUser] = useState<SessionUser | null>(null);
  const [busy, setBusy] = useState(false);

  const probe = useCallback(async () => {
    try {
      const me = await createCentralAuthClient(API_BASE).me();
      setUser(me ? { name: me.user.name ?? null, email: me.user.email ?? null } : null);
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    void probe();
    // Global logout in any Fixna tab drops this tab's identity immediately.
    return watchAuthState(() => setUser(null));
  }, [probe, pathname]);

  if (pathname === "/login") {
    return <>{children}</>;
  }

  return (
    <ProductShell
      productName="Invoice Assistant"
      productSub="Document intelligence"
      nav={navigation}
      user={user}
      showSignIn={!user}
      signInHref="/login"
      loggingOut={busy}
      onLogout={async () => {
        setBusy(true);
        try {
          await globalLogout(API_BASE);
          localStorage.removeItem("accessToken");
          localStorage.removeItem("refreshToken");
          setUser(null);
          router.replace("/login");
        } finally {
          setBusy(false);
        }
      }}
    >
      {children}
    </ProductShell>
  );
}
