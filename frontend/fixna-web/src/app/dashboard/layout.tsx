import type { Metadata } from "next";
import type { ReactNode } from "react";
import { cookies, headers } from "next/headers";
import "../portal.css";
import "../portal-pages.css";
import "../portal-responsive.css";

export const metadata: Metadata = {
  title: { default: "Dashboard", template: "%s | Fixna Dashboard" },
  robots: { index: false, follow: false },
};
import { redirect } from "next/navigation";
import { platformApiOrigin } from "@/app/api/auth/proxy";
import { PortalAuthProvider } from "@/components/portal/portal-auth";
import { PortalShell } from "@/components/portal/portal-shell";
import { loginUrlForDestination, SESSION_EXPIRED_MESSAGE } from "@/lib/auth-redirects";

/**
 * Authenticated portal layout (server component).
 *
 * Defense in depth: the edge proxy (`src/proxy.ts`) gates on cookie
 * presence, this layout asks the central identity (`GET /me`) whether the
 * session is actually valid before rendering anything, and the client
 * provider re-probes on mount (expiry, cross-tab logout). The backend
 * remains the authority for every protected resource.
 *
 * On a 401 (missing/expired/revoked session) the user is sent to /login
 * with `returnTo` preserving the requested portal page, so a fresh
 * sign-in lands them back where they were headed.
 */
export default async function DashboardLayout({ children }: { children: ReactNode }) {
  const cookieStore = await cookies();
  const headerStore = await headers();
  const sessionCookie = cookieStore.get("FIXNA_SESSION")?.value ?? "";
  const forwardedCookies =
    headerStore.get("cookie") ?? (sessionCookie ? `FIXNA_SESSION=${sessionCookie}` : "");

  let authenticated = false;
  try {
    const res = await fetch(`${platformApiOrigin()}/api/v1/platform/auth/me`, {
      headers: {
        Accept: "application/json",
        ...(forwardedCookies ? { Cookie: forwardedCookies } : {}),
      },
      cache: "no-store",
    });
    authenticated = res.ok;
  } catch {
    authenticated = false;
  }

  if (!authenticated) {
    redirect(loginUrlForDestination("/dashboard", SESSION_EXPIRED_MESSAGE));
  }

  return (
    <PortalAuthProvider>
      <PortalShell>{children}</PortalShell>
    </PortalAuthProvider>
  );
}
