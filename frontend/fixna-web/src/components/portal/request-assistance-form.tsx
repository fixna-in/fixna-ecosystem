"use client";

import { useState, type FormEvent } from "react";
import { PortalApiError, submitAccessRequest } from "@/lib/portal-api";
import type { PortalProductCode } from "@/lib/platform-bff";
import { usePortalAuth } from "./portal-auth";

const REQUEST_TYPES = [
  { value: "PRODUCT_ACCESS", label: "Product access" },
  { value: "PRODUCT_ONBOARDING", label: "Product onboarding" },
  { value: "PRODUCT_INFORMATION", label: "Product information" },
  { value: "PRICING_ENQUIRY", label: "Pricing enquiry" },
  { value: "TECHNICAL_ASSISTANCE", label: "Technical assistance" },
  { value: "OTHER", label: "Other" },
] as const;

/**
 * Request Assistance form (central `POST /platform/product-access-requests`).
 * Used for products the user cannot yet open. The owning user is derived
 * from the central session server-side; contact details default to the
 * signed-in identity but stay editable for the enquiry.
 */
export function RequestAssistanceForm({
  productCode,
  productName,
  onSubmitted,
}: {
  productCode: PortalProductCode;
  productName: string;
  onSubmitted?: () => void;
}) {
  const { me } = usePortalAuth();
  const [busy, setBusy] = useState(false);
  const [submitted, setSubmitted] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      const res = await submitAccessRequest({
        productCode,
        requestType: String(form.get("requestType") ?? "PRODUCT_ACCESS"),
        organizationName: String(form.get("organizationName") ?? "") || undefined,
        contactName: String(form.get("contactName") ?? ""),
        contactEmail: String(form.get("contactEmail") ?? ""),
        phone: String(form.get("phone") ?? "") || undefined,
        message: String(form.get("message") ?? ""),
        consent: form.get("consent") === "on",
        website: String(form.get("website") ?? ""),
      });
      setSubmitted(res.requestId);
      onSubmitted?.();
    } catch (err) {
      if (err instanceof PortalApiError) {
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
        setError(
          err.status === 401
            ? "Your session has expired. Please sign in again."
            : err.message,
        );
      } else {
        setError("Could not submit your request. Please try again.");
      }
    } finally {
      setBusy(false);
    }
  }

  if (submitted) {
    return (
      <div className="portal-alert portal-alert--success" role="status">
        <h3>Request submitted</h3>
        <p>
          Thank you - your request for {productName} has been recorded
          (reference {submitted.slice(0, 8)}). The Fixna team will review it
          and contact you using the details provided.
        </p>
      </div>
    );
  }


  const fieldError = (name: string) =>
    fieldErrors[name] ? <span className="error-text" role="alert">{fieldErrors[name]}</span> : null;

  return (
    <form className="portal-form" onSubmit={handleSubmit} noValidate>
      <div className="field">
        <label htmlFor={`ra-type-${productCode}`}>Request type</label>
        <select id={`ra-type-${productCode}`} name="requestType" defaultValue="PRODUCT_ACCESS" disabled={busy}>
          {REQUEST_TYPES.map((t) => (
            <option key={t.value} value={t.value}>{t.label}</option>
          ))}
        </select>
        {fieldError("requestType")}
      </div>

      <div className="portal-form-grid">
        <div className="field">
          <label htmlFor={`ra-name-${productCode}`}>Your name</label>
          <input id={`ra-name-${productCode}`} name="contactName" type="text" autoComplete="name" defaultValue={me?.user.name ?? ""} required disabled={busy} aria-invalid={fieldErrors.contactName ? true : undefined} />
          {fieldError("contactName")}
        </div>
        <div className="field">
          <label htmlFor={`ra-email-${productCode}`}>Email</label>
          <input id={`ra-email-${productCode}`} name="contactEmail" type="email" autoComplete="email" defaultValue={me?.user.email ?? ""} required disabled={busy} aria-invalid={fieldErrors.contactEmail ? true : undefined} />
          {fieldError("contactEmail")}
        </div>
      </div>

      <div className="portal-form-grid">
        <div className="field">
          <label htmlFor={`ra-org-${productCode}`}>Organization (optional)</label>
          <input id={`ra-org-${productCode}`} name="organizationName" type="text" autoComplete="organization" disabled={busy} />
        </div>
        <div className="field">
          <label htmlFor={`ra-phone-${productCode}`}>Phone (optional)</label>
          <input id={`ra-phone-${productCode}`} name="phone" type="tel" autoComplete="tel" disabled={busy} />
        </div>
      </div>

      <div className="field">
        <label htmlFor={`ra-message-${productCode}`}>How can we help with {productName}?</label>
        <textarea id={`ra-message-${productCode}`} name="message" rows={4} required disabled={busy} placeholder="Tell us about your team, goals, or access requirements..." aria-invalid={fieldErrors.message ? true : undefined} />
        {fieldError("message")}
      </div>

      <div className="field portal-consent">
        <input id={`ra-consent-${productCode}`} name="consent" type="checkbox" disabled={busy} aria-invalid={fieldErrors.consent ? true : undefined} />
        <label htmlFor={`ra-consent-${productCode}`}>I confirm Fixna may contact me about this request.</label>
        {fieldError("consent")}
      </div>

      <div className="hp-field" aria-hidden="true">
        <label htmlFor={`ra-website-${productCode}`}>Leave this field empty</label>
        <input id={`ra-website-${productCode}`} name="website" type="text" tabIndex={-1} autoComplete="off" spellCheck={false} />
      </div>

      {error ? <p className="form-error" role="alert">{error}</p> : null}

      <button type="submit" className="button button-primary" disabled={busy}>
        {busy ? "Submitting..." : "Submit request"}
      </button>
    </form>
  );
}
