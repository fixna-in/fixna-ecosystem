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
    <div className="fixna-tenant-selector" style={{ display: "inline-flex", alignItems: "center", gap: "8px" }}>
      <label htmlFor="fixna-tenant-select" style={{ fontSize: "0.85rem", opacity: 0.8 }}>Tenant:</label>
      <select
        id="fixna-tenant-select"
        value={selectedTenantId ?? ""}
        onChange={(e) => setSelectedTenantId(e.target.value || null)}
        style={{ padding: "4px 8px", borderRadius: "6px", border: "1px solid var(--border, #ccc)", background: "var(--surface, #fff)" }}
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
    <div className="fixna-access-required" style={{ padding: "2rem", border: "1px solid var(--border, #e2e8f0)", borderRadius: "12px", background: "var(--surface-muted, #f8fafc)", margin: "2rem 0" }}>
      <span className="eyebrow" style={{ color: "var(--primary, #0066ff)", fontSize: "0.75rem", fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.1em" }}>Access State: {access?.accessState ?? "DISCOVERY_ONLY"}</span>
      <h3 style={{ fontSize: "1.5rem", fontWeight: 700, margin: "0.5rem 0" }}>Product access required</h3>
      <p style={{ color: "var(--muted, #64748b)", maxWidth: "600px", marginBottom: "1.5rem" }}>
        You currently don't have operational access to {productTitle}&apos;s workspaces and features. You can explore product capabilities and learn how it helps, or request assistance from our team.
      </p>
      <div style={{ display: "flex", gap: "1rem", flexWrap: "wrap" }}>
        <Link href={requestAccessHref} className="button button-primary" style={{ padding: "0.5rem 1rem", background: "var(--primary, #0066ff)", color: "var(--primary-foreground, #fff)", borderRadius: "8px", textDecoration: "none", fontWeight: 500 }}>
          Request Assistance ↗
        </Link>
        <a href="#features" className="button button-secondary" style={{ padding: "0.5rem 1rem", border: "1px solid var(--border, #cbd5e1)", borderRadius: "8px", textDecoration: "none", fontWeight: 500, color: "inherit" }}>
          Explore Features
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
      <div className="fixna-request-success" style={{ padding: "2.5rem", background: "var(--surface, #fff)", border: "1px solid var(--border, #e2e8f0)", borderRadius: "12px", textAlign: "center" }}>
        <h3 style={{ fontSize: "1.5rem", color: "var(--success, #16a34a)", marginBottom: "1rem" }}>Request submitted successfully</h3>
        <p style={{ color: "var(--muted, #64748b)", maxWidth: "500px", margin: "0 auto 1.5rem" }}>
          Your enquiry for {productName} has been recorded (Reference: <span style={{ fontFamily: "monospace" }}>{submittedId.slice(0, 8)}</span>). The Fixna team will review your requirements and contact you shortly.
        </p>
        <Link href="/" className="button button-primary" style={{ padding: "0.5rem 1.5rem", background: "var(--primary, #0066ff)", color: "var(--primary-foreground, #fff)", borderRadius: "8px", textDecoration: "none" }}>
          Return to Overview
        </Link>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="fixna-request-form" style={{ display: "grid", gap: "1.25rem", maxWidth: "600px" }}>
      <div>
        <h2 style={{ fontSize: "1.75rem", fontWeight: 700, marginBottom: "0.50rem" }}>Request assistance for {productName}</h2>
        <p style={{ color: "var(--muted, #64748b)", fontSize: "0.95rem" }}>
          Tell us about your organization and how you plan to use {productName}. Our team will help with onboarding and access requirements.
        </p>
      </div>

      {error && <div role="alert" style={{ padding: "0.75rem", background: "#fef2f2", color: "#b91c1c", borderRadius: "6px", fontSize: "0.9rem" }}>{error}</div>}

      <div style={{ display: "none" }}>
        <label htmlFor="website">Website (leave blank)</label>
        <input id="website" {...register("website")} tabIndex={-1} autoComplete="off" />
      </div>

      <div>
        <label style={{ display: "block", fontSize: "0.85rem", fontWeight: 600, marginBottom: "0.35rem" }}>Request Type</label>
        <select {...register("requestType")} style={{ width: "100%", padding: "0.6rem", borderRadius: "8px", border: "1px solid var(--border, #cbd5e1)", background: "var(--surface, #fff)" }}>
          <option value="PRODUCT_ACCESS">Product Access</option>
          <option value="PRODUCT_ONBOARDING">Product Onboarding</option>
          <option value="PRICING_ENQUIRY">Pricing or Commercial Enquiry</option>
          <option value="TECHNICAL_ASSISTANCE">Technical Assistance</option>
          <option value="OTHER">Other</option>
        </select>
        {errors.requestType && <span style={{ color: "#b91c1c", fontSize: "0.8rem" }}>{errors.requestType.message}</span>}
      </div>

      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem" }}>
        <div>
          <label style={{ display: "block", fontSize: "0.85rem", fontWeight: 600, marginBottom: "0.35rem" }}>Your Name</label>
          <input {...register("contactName")} style={{ width: "100%", padding: "0.6rem", borderRadius: "8px", border: "1px solid var(--border, #cbd5e1)", background: "var(--surface, #fff)" }} />
          {errors.contactName && <span style={{ color: "#b91c1c", fontSize: "0.8rem" }}>{errors.contactName.message}</span>}
        </div>
        <div>
          <label style={{ display: "block", fontSize: "0.85rem", fontWeight: 600, marginBottom: "0.35rem" }}>Organization Name</label>
          <input {...register("organizationName")} placeholder="Optional" style={{ width: "100%", padding: "0.6rem", borderRadius: "8px", border: "1px solid var(--border, #cbd5e1)", background: "var(--surface, #fff)" }} />
        </div>
      </div>

      <div>
        <label style={{ display: "block", fontSize: "0.85rem", fontWeight: 600, marginBottom: "0.35rem" }}>Phone Number</label>
        <input {...register("phone")} placeholder="Optional" style={{ width: "100%", padding: "0.6rem", borderRadius: "8px", border: "1px solid var(--border, #cbd5e1)", background: "var(--surface, #fff)" }} />
      </div>

      <div>
        <label style={{ display: "block", fontSize: "0.85rem", fontWeight: 600, marginBottom: "0.35rem" }}>Details / Requirement</label>
        <textarea {...register("message")} rows={4} placeholder="Describe your team, goals, or access requirements..." style={{ width: "100%", padding: "0.6rem", borderRadius: "8px", border: "1px solid var(--border, #cbd5e1)", background: "var(--surface, #fff)" }} />
        {errors.message && <span style={{ color: "#b91c1c", fontSize: "0.8rem" }}>{errors.message.message}</span>}
      </div>

      <div style={{ display: "flex", alignItems: "flex-start", gap: "0.5rem" }}>
        <input type="checkbox" id="consent" {...register("consent")} style={{ marginTop: "0.2rem" }} />
        <label htmlFor="consent" style={{ fontSize: "0.85rem", color: "var(--muted, #64748b)" }}>
          I consent to Fixna contacting me regarding this product enquiry in accordance with the Privacy Policy.
        </label>
      </div>
      {errors.consent && <span style={{ color: "#b91c1c", fontSize: "0.8rem" }}>{errors.consent.message}</span>}

      <button type="submit" disabled={isSubmitting} style={{ padding: "0.75rem 1.5rem", background: "var(--primary, #0066ff)", color: "var(--primary-foreground, #fff)", fontWeight: 600, border: "0", borderRadius: "8px", cursor: "pointer", opacity: isSubmitting ? 0.7 : 1 }}>
        {isSubmitting ? "Submitting enquiry…" : "Submit Request Assistance"}
      </button>
    </form>
  );
}

export type RequestFormInput = z.infer<typeof RequestFormSchema>;
