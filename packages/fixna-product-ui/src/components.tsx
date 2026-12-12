"use client";

import React, { useState } from "react";
import Link from "next/link";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useProductAccess } from "./access-context";

export function TenantSelector() {
  const { access, selectedTenantId, setSelectedTenantId } = useProductAccess();
  if (!access || access.eligibleTenants.length <= 1) return null;
  return (
    <div className="fixna-tenant-selector">
      <label htmlFor="fixna-tenant-select">Workspace</label>
      <select
        id="fixna-tenant-select"
        value={selectedTenantId ?? ""}
        onChange={(e) => setSelectedTenantId(e.target.value || null)}
      >
        {access.eligibleTenants.map((t) => (
          <option key={t.tenantId} value={t.tenantId}>
            {t.tenantName} ({t.roleCode ?? "MEMBER"})
          </option>
        ))}
      </select>
    </div>
  );
}

export function ProductAccessStatusBadge() {
  const { access, status } = useProductAccess();
  if (status === "loading") return <span className="fixna-badge muted">Checking access…</span>;
  if (!access || !access.authenticated) return <span className="fixna-badge muted">Discovery access</span>;
  if (access.operationalAccess) return <span className="fixna-badge success">Operational access active</span>;
  return <span className="fixna-badge warning">Access required for features</span>;
}

export function ProductAccessRequiredBanner({ productTitle, requestAccessHref = "/request-access" }: { productTitle: string; requestAccessHref?: string }) {
  const { access } = useProductAccess();
  if (access?.operationalAccess) return null;

  return (
    <div className="fixna-access-required">
      <span className="fx-eyebrow">Access state: {(access?.accessState ?? "DISCOVERY_ONLY").toLowerCase().replace(/_/g, " ")}</span>
      <h3>Product access required</h3>
      <p>
        You currently don&apos;t have operational access to {productTitle}&apos;s workspaces and
        features. You can explore product capabilities and learn how it helps, or request
        assistance from our team.
      </p>
      <div className="fixna-access-actions">
        <Link href={requestAccessHref} className="button button-primary">
          Request assistance
        </Link>
        <a href="#features" className="button button-secondary">
          Explore features
        </a>
      </div>
    </div>
  );
}


const RequestFormSchema = z.object({
  requestType: z.string().min(1),
  organizationName: z.string().optional(),
  contactName: z.string().min(1),
  phone: z.string().optional(),
  message: z.string().min(5),
  consent: z.boolean(),
  website: z.string().optional(),
});


export function RequestAssistanceForm({ productCode, productName }: { productCode: string; productName: string }) {
  const { authClient, me } = useProductAccess();
  const [submittedId, setSubmittedId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RequestFormInput>({
    resolver: zodResolver(RequestFormSchema as any),
    defaultValues: {
      requestType: "PRODUCT_ACCESS",
      contactName: me?.user.name ?? "",
      consent: false,
      website: "",
    },
  });

  const onSubmit = async (data: RequestFormInput) => {
    setError(null);
    try {
      const res = await authClient.submitAccessRequest({
        productCode,
        requestType: data.requestType,
        organizationName: data.organizationName,
        contactName: data.contactName,
        contactEmail: me?.user.email ?? "user@fixna.in",
        phone: data.phone,
        message: data.message,
        consent: data.consent,
        website: data.website,
      });
      setSubmittedId(res.requestId);
    } catch (err: unknown) {
      const msg = (err as { message?: string }).message || "Failed to submit request. Please try again.";
      setError(msg);
    }
  };

  if (submittedId) {
    return (
      <div className="fixna-request-success">
        <h3>Request submitted successfully</h3>
        <p>
          Your enquiry for {productName} has been recorded (Reference:{" "}
          <span style={{ fontFamily: "var(--font-mono)" }}>{submittedId.slice(0, 8)}</span>). The
          Fixna team will review your requirements and contact you shortly.
        </p>
        <Link href="/" className="button button-primary">
          Return to overview
        </Link>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="fixna-request-form">
      <div>
        <h2>Request assistance for {productName}</h2>
        <p className="fx-page-sub">
          Tell us about your organization and how you plan to use {productName}. Our team will
          help with onboarding and access requirements.
        </p>
      </div>

      {error ? (
        <div role="alert" className="fx-alert fx-alert--error">
          <p>{error}</p>
        </div>
      ) : null}

      <div style={{ display: "none" }} aria-hidden="true">
        <label htmlFor="website">Website (leave blank)</label>
        <input id="website" {...register("website")} tabIndex={-1} autoComplete="off" />
      </div>

      <div className="field">
        <label htmlFor="fx-request-type">Request type</label>
        <select id="fx-request-type" {...register("requestType")} aria-invalid={!!errors.requestType || undefined}>
          <option value="PRODUCT_ACCESS">Product access</option>
          <option value="PRODUCT_ONBOARDING">Product onboarding</option>
          <option value="PRICING_ENQUIRY">Pricing or commercial enquiry</option>
          <option value="TECHNICAL_ASSISTANCE">Technical assistance</option>
          <option value="OTHER">Other</option>
        </select>
        {errors.requestType ? <span className="field-error">{errors.requestType.message}</span> : null}
      </div>

      <div className="fixna-form-row">
        <div className="field">
          <label htmlFor="fx-request-name">Your name</label>
          <input id="fx-request-name" autoComplete="name" {...register("contactName")} aria-invalid={!!errors.contactName || undefined} />
          {errors.contactName ? <span className="field-error">{errors.contactName.message}</span> : null}
        </div>
        <div className="field">
          <label htmlFor="fx-request-org">Organization name</label>
          <input id="fx-request-org" autoComplete="organization" placeholder="Optional" {...register("organizationName")} />
        </div>
      </div>

      <div className="field">
        <label htmlFor="fx-request-phone">Phone number</label>
        <input id="fx-request-phone" type="tel" autoComplete="tel" placeholder="Optional" {...register("phone")} />
      </div>

      <div className="field">
        <label htmlFor="fx-request-message">Details / requirement</label>
        <textarea id="fx-request-message" rows={4} placeholder="Describe your team, goals, or access requirements…" {...register("message")} aria-invalid={!!errors.message || undefined} />
        {errors.message ? <span className="field-error">{errors.message.message}</span> : null}
      </div>

      <div>
        <div className="fixna-consent">
          <input type="checkbox" id="consent" {...register("consent")} />
          <label htmlFor="consent">
            I consent to Fixna contacting me regarding this product enquiry in accordance with
            the Privacy Policy.
          </label>
        </div>
        {errors.consent ? <span className="field-error">{errors.consent.message}</span> : null}
      </div>

      <button type="submit" className="button button-primary" disabled={isSubmitting}>
        {isSubmitting ? "Submitting enquiry…" : "Submit request assistance"}
      </button>
    </form>
  );
}

export type RequestFormInput = z.infer<typeof RequestFormSchema>;
