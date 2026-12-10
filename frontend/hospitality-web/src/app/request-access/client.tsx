"use client";

import React, { useState } from "react";
import Link from "next/link";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { ProductAccessProvider, RequestAssistanceForm, TenantSelector } from "@fixna/product-ui";
import { platformApiOrigin } from "@/lib/sso";
import { API_BASE } from "@/lib/api-base";

export default function RequestAccessClient() {
  const origin = platformApiOrigin(API_BASE);
  // Hospitality's root Providers has no QueryClientProvider; the shared
  // ProductAccessProvider uses React Query, so provide a local client here
  // instead of changing the app-wide provider composition.
  const [queryClient] = useState(() => new QueryClient());

  return (
    <QueryClientProvider client={queryClient}>
      <ProductAccessProvider apiOrigin={origin} productCode="HOSPITALITY">
        <div className="max-w-3xl mx-auto px-4 py-12">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "2rem" }}>
            <Link href="/" style={{ color: "var(--primary, #0066ff)", textDecoration: "none", fontWeight: 500 }}>
              ← Back to Hospitality
            </Link>
            <TenantSelector />
          </div>
          <RequestAssistanceForm productCode="HOSPITALITY" productName="Fixna Hospitality" />
        </div>
      </ProductAccessProvider>
    </QueryClientProvider>
  );
}
