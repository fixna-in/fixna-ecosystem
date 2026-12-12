import type { PortalProductCode } from "./platform-bff";

/**
 * Static presentation catalogue for the five portal products.
 *
 * Descriptions prefer the live registry payload (`GET /platform/products`
 * → tagline/description/statusNote/productUrl) and fall back to this copy
 * when the registry is unreachable (e.g. preview environments without the
 * API). Fallbacks mirror the registry seed (platform V6) and the public
 * product pages — they describe the product, never the user's access.
 * Access state itself is never derived here; it comes exclusively from
 * `GET /platform/products/{code}/access`.
 */

export interface PortalProductPresentation {
  productCode: PortalProductCode;
  /** Short name shown on cards ("LocalBoost"). */
  name: string;
  /** Two-letter monogram used in the product tile. */
  monogram: string;
  category: string;
  tagline: string;
  description: string;
  statusNote: string;
  /** Public product URL (used only when operational access is granted). */
  fallbackUrl: string;
}

export const PORTAL_PRODUCTS: PortalProductPresentation[] = [
  {
    productCode: "LOCALBOOST",
    name: "LocalBoost",
    monogram: "LB",
    category: "Marketing intelligence",
    tagline: "Grow your local business with smarter campaigns",
    description:
      "Campaigns, businesses, leads and analytics for local businesses, with advisory AI recommendations you approve.",
    statusNote:
      "Advertising-platform execution currently uses simulated (mock) adapters — no live ad spend occurs.",
    fallbackUrl: "https://app.fixna.in/",
  },
  {
    productCode: "CONSULTING",
    name: "Consulting",
    monogram: "CO",
    category: "Technology consulting",
    tagline: "Consulting delivery in one clear workspace",
    description:
      "Clients, projects, meetings, proposals and invoicing for consulting practices, with a client portal.",
    statusNote:
      "Early access. Payment recording only (no payment gateway); AI drafting is advisory and requires human review.",
    fallbackUrl: "https://consulting.fixna.in/",
  },
  {
    productCode: "WEBSITE_AUDIT",
    name: "Website Audit",
    monogram: "WA",
    category: "Website intelligence",
    tagline: "Automated website audits with evidence-based findings",
    description:
      "Technical SEO, performance, accessibility and security checks with prioritized remediation guidance.",
    statusNote: "Publicly available.",
    fallbackUrl: "https://websiteaudit.fixna.in/",
  },
  {
    productCode: "INVOICE_ASSISTANT",
    name: "Invoice Assistant",
    monogram: "IA",
    category: "Document intelligence",
    tagline: "Invoices and receipts into structured, reviewable records",
    description:
      "Private PDF intake and extraction with field-level confidence and CSV/JSON export.",
    statusNote: "Publicly available.",
    fallbackUrl: "https://invoice.fixna.in/",
  },
  {
    productCode: "HOSPITALITY",
    name: "Hospitality",
    monogram: "HO",
    category: "Hospitality operations",
    tagline: "Hospitality operations, in development",
    description:
      "A configurable platform for hotel and hospitality operations. Operational modules are being built.",
    statusNote: "Early access — onboarding available; operational features are planned, not yet live.",
    fallbackUrl: "https://hospitality.fixna.in/",
  },
];

export const PORTAL_PRODUCT_BY_CODE: Record<PortalProductCode, PortalProductPresentation> =
  Object.fromEntries(PORTAL_PRODUCTS.map((p) => [p.productCode, p])) as Record<
    PortalProductCode,
    PortalProductPresentation
  >;

/** Registry status → public status vocabulary ("ACTIVE" cases). */
export function registryStatusLabel(status: string | null | undefined): string {
  switch ((status ?? "").toUpperCase()) {
    case "ACTIVE":
      return "Available";
    case "BETA":
      return "Early access";
    case "COMING_SOON":
      return "Coming soon";
    case "DEPRECATED":
      return "Deprecated";
    case "INACTIVE":
    case "SUSPENDED":
      return "Unavailable";
    default:
      return status ? status : "Available";
  }
}
