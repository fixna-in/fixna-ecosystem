import { describe, expect, it } from "vitest";
import {
  CONTACT_AUTH_REQUIRED_CODE,
  CONTACT_LOGIN_MESSAGE,
  CONTACT_PATH,
  isContactAuthRequiredMessage,
  loginUrlForContact,
  signupUrlForContact,
} from "./contact-access";
import { sanitizeReturnTo } from "@fixna/auth-client/return-to";

describe("contact gate URLs", () => {
  it("points logged-out visitors at login with returnTo=/contact and the gate message code", () => {
    const url = loginUrlForContact();
    expect(url.startsWith("/login?")).toBe(true);
    const params = new URLSearchParams(url.split("?")[1]);
    expect(params.get("returnTo")).toBe("/contact");
    expect(params.get("message")).toBe(CONTACT_AUTH_REQUIRED_CODE);
    // Post-login redirect must land back on the contact form (allowlist check).
    expect(sanitizeReturnTo(params.get("returnTo"))).toBe(CONTACT_PATH);
  });

  it("does the same for sign-up", () => {
    const url = signupUrlForContact();
    expect(url.startsWith("/signup?")).toBe(true);
    const params = new URLSearchParams(url.split("?")[1]);
    expect(params.get("returnTo")).toBe("/contact");
    expect(params.get("message")).toBe(CONTACT_AUTH_REQUIRED_CODE);
  });

  it("shows the logged-in-only message only for the gate code", () => {
    expect(isContactAuthRequiredMessage(CONTACT_AUTH_REQUIRED_CODE)).toBe(true);
    expect(isContactAuthRequiredMessage(null)).toBe(false);
    expect(isContactAuthRequiredMessage(undefined)).toBe(false);
    expect(isContactAuthRequiredMessage("something-else")).toBe(false);
    expect(CONTACT_LOGIN_MESSAGE).toContain("log in");
    expect(CONTACT_LOGIN_MESSAGE).toContain("only signed-in users can contact us");
  });
});