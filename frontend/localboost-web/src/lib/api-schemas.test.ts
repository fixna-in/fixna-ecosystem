import { describe, expect, it } from "vitest";
import { LoginSchema, RegisterSchema } from "@/lib/auth-api";
import { CampaignInputSchema } from "@/lib/campaign-api";
import { toApiError } from "@/lib/api-client";

describe("auth schemas", () => {
  it("rejects invalid login", () => {
    expect(LoginSchema.safeParse({ email: "x", password: "" }).success).toBe(
      false,
    );
  });

  // Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 5): there are no
  // module tokens to parse — login/register only validate the form and then
  // call the central /api/v1/platform/auth/** endpoints.
  it("rejects invalid registration", () => {
    expect(
      RegisterSchema.safeParse({
        email: "x",
        password: "short",
        tenantName: "",
      }).success,
    ).toBe(false);
  });
});

describe("campaign input", () => {
  it("rejects non-positive budget", () => {
    expect(
      CampaignInputSchema.safeParse({
        businessId: "b1",
        name: "x",
        objective: "PROMOTION",
        totalBudget: 0,
      }).success,
    ).toBe(false);
  });
});

describe("api error mapping", () => {
  it("maps network failures", () => {
    expect(toApiError(new Error("boom")).code).toBe("NETWORK_ERROR");
  });
});
