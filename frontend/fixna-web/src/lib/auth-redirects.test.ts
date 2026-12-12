import { describe, expect, it } from "vitest";
import { authNoticeText, loginUrlForDestination, resolvePostAuthRedirect } from "./auth-redirects";

describe("resolvePostAuthRedirect", () => {
  it("defaults to the portal dashboard without a returnTo", () => {
    expect(resolvePostAuthRedirect(null)).toBe("/dashboard");
    expect(resolvePostAuthRedirect("")).toBe("/dashboard");
    expect(resolvePostAuthRedirect("/")).toBe("/dashboard");
  });

  it("preserves in-app portal destinations", () => {
    expect(resolvePostAuthRedirect("/dashboard")).toBe("/dashboard");
    expect(resolvePostAuthRedirect("/dashboard/settings")).toBe("/dashboard/settings");
    expect(resolvePostAuthRedirect("/dashboard/products")).toBe("/dashboard/products");
  });

  it("preserves other same-origin destinations", () => {
    expect(resolvePostAuthRedirect("/contact")).toBe("/contact");
    expect(resolvePostAuthRedirect("/what-we-do")).toBe("/what-we-do");
  });

  it("collapses auth-loop destinations back to the dashboard", () => {
    expect(resolvePostAuthRedirect("/login")).toBe("/dashboard");
    expect(resolvePostAuthRedirect("/signup")).toBe("/dashboard");
    expect(resolvePostAuthRedirect("/api/auth/me")).toBe("/dashboard");
  });

  it("rejects external and protocol-relative URLs (open-redirect guard)", () => {
    expect(resolvePostAuthRedirect("https://evil.example/phish")).toBe("/dashboard");
    expect(resolvePostAuthRedirect("//evil.example/phish")).toBe("/dashboard");
    expect(resolvePostAuthRedirect("javascript:alert(1)")).toBe("/dashboard");
  });
});

describe("loginUrlForDestination", () => {
  it("carries the destination and message", () => {
    const url = loginUrlForDestination("/dashboard/settings", "session-expired");
    expect(url.startsWith("/login?")).toBe(true);
    expect(url).toContain("message=session-expired");
    expect(url).toContain("returnTo=%2Fdashboard%2Fsettings");
  });

  it("omits returnTo for the root destination", () => {
    const url = loginUrlForDestination("/", "auth-required");
    expect(url).not.toContain("returnTo=");
  });
});

describe("authNoticeText", () => {
  it("maps known codes to human text and unknown codes to null", () => {
    expect(authNoticeText("auth-required")).toContain("sign in");
    expect(authNoticeText("session-expired")).toContain("expired");
    expect(authNoticeText("signed-out")).toContain("signed out");
    expect(authNoticeText("whatever")).toBeNull();
    expect(authNoticeText(null)).toBeNull();
  });
});
