import { afterEach, describe, expect, it, vi } from "vitest";
import {
  platformApiOrigin,
  proxyToPlatformAuth,
  resolvePlatformApiOrigin,
} from "./proxy";

describe("resolvePlatformApiOrigin", () => {
  it("preserves an explicit origin and strips trailing slashes", () => {
    expect(resolvePlatformApiOrigin("https://api.example.com/", "production")).toBe(
      "https://api.example.com",
    );
    expect(resolvePlatformApiOrigin("http://localhost:8080/", "development")).toBe(
      "http://localhost:8080",
    );
  });

  it("drops any path pasted into the env value (origin only)", () => {
    expect(resolvePlatformApiOrigin("https://api.example.com/api/v1", "production")).toBe(
      "https://api.example.com",
    );
  });

  it("repairs a schemeless production host with https://", () => {
    expect(resolvePlatformApiOrigin("api.example.com", "production")).toBe(
      "https://api.example.com",
    );
  });

  it("repairs a schemeless localhost value with http://", () => {
    expect(resolvePlatformApiOrigin("localhost:8080", "development")).toBe(
      "http://localhost:8080",
    );
    expect(resolvePlatformApiOrigin("127.0.0.1:8080", "development")).toBe(
      "http://127.0.0.1:8080",
    );
  });

  it("falls back to localhost only outside production when unset", () => {
    expect(resolvePlatformApiOrigin(undefined, "development")).toBe("http://localhost:8080");
    expect(resolvePlatformApiOrigin("   ", "test")).toBe("http://localhost:8080");
  });

  it("never silently falls back to localhost in production when unset", () => {
    // Regression guard for the 2026-12-11 prod login outage: a missing env
    // var must fail closed (empty = unconfigured), not call localhost.
    expect(resolvePlatformApiOrigin(undefined, "production")).toBe("");
    expect(resolvePlatformApiOrigin("", "production")).toBe("");
    expect(resolvePlatformApiOrigin("   ", "production")).toBe("");
  });

  it("falls back when the value is not a valid URL", () => {
    expect(resolvePlatformApiOrigin("https://", "production")).toBe("");
    expect(resolvePlatformApiOrigin("https://", "development")).toBe("http://localhost:8080");
    expect(resolvePlatformApiOrigin("://", "production")).toBe("");
    expect(resolvePlatformApiOrigin("not a url", "development")).toBe("http://localhost:8080");
    expect(resolvePlatformApiOrigin("not a url", "production")).toBe("");
  });
});

describe("platformApiOrigin", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("reads FIXNA_API_ORIGIN from the environment", () => {
    vi.stubEnv("FIXNA_API_ORIGIN", "https://api.example.com/");
    expect(platformApiOrigin()).toBe("https://api.example.com");
  });
});

describe("proxyToPlatformAuth", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
    vi.restoreAllMocks();
  });

  it("returns 503 AUTH_UNAVAILABLE and never calls localhost when FIXNA_API_ORIGIN is unset in production", async () => {
    vi.stubEnv("NODE_ENV", "production");
    vi.stubEnv("FIXNA_API_ORIGIN", "");
    vi.spyOn(console, "error").mockImplementation(() => {});
    const fetchSpy = vi.spyOn(globalThis, "fetch");

    const response = await proxyToPlatformAuth("/api/v1/platform/auth/login", {
      email: "a@example.com",
      password: "secret-password",
    });

    expect(response.status).toBe(503);
    const data = await response.json();
    expect(data.code).toBe("AUTH_UNAVAILABLE");
    for (const call of fetchSpy.mock.calls) {
      expect(String(call[0])).not.toContain("localhost");
    }
  });
});
