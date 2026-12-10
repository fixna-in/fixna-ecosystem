import type { ProductNavigationItem } from "@fixna/product-ui";

export const localBoostNavigation: ProductNavigationItem[] = [
  { id: "overview", label: "Overview", href: "/", product: "LOCALBOOST", visibility: "PUBLIC", order: 10 },
  { id: "features", label: "Features", href: "/#features", product: "LOCALBOOST", visibility: "PUBLIC", order: 20 },
  { id: "how-it-works", label: "How It Works", href: "/#how-it-works", product: "LOCALBOOST", visibility: "PUBLIC", order: 30 },
  { id: "request-access", label: "Request Access", href: "/request-access", product: "LOCALBOOST", visibility: "DISCOVERY", order: 40 },
  { id: "dashboard", label: "Dashboard", href: "/dashboard", product: "LOCALBOOST", visibility: "AUTHORIZED", order: 50 },
  { id: "businesses", label: "Businesses", href: "/businesses", product: "LOCALBOOST", visibility: "AUTHORIZED", order: 60 },
  { id: "campaigns", label: "Campaigns", href: "/campaigns", product: "LOCALBOOST", visibility: "AUTHORIZED", order: 70 },
  { id: "leads", label: "Leads", href: "/leads", product: "LOCALBOOST", visibility: "AUTHORIZED", order: 80 },
];
