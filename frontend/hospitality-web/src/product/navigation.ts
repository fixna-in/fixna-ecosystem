import type { ProductNavigationItem } from "@fixna/product-ui";

/**
 * Fixna Hospitality navigation.
 *
 * Operational Hospitality modules are not yet generally available, so the
 * default landing page exposes discovery items only. "Dashboard" exists as
 * an authenticated placeholder route and is therefore gated on AUTHORIZED
 * visibility; it must not be presented as a finished operational module.
 */
export const hospitalityNavigation: ProductNavigationItem[] = [
  { id: "overview", label: "Overview", href: "/", product: "HOSPITALITY", visibility: "PUBLIC", order: 10 },
  { id: "features", label: "Features", href: "/#features", product: "HOSPITALITY", visibility: "PUBLIC", order: 20 },
  { id: "request-access", label: "Request Access", href: "/request-access", product: "HOSPITALITY", visibility: "DISCOVERY", order: 30 },
  { id: "dashboard", label: "Dashboard", href: "/dashboard", product: "HOSPITALITY", visibility: "AUTHORIZED", order: 40 },
];
