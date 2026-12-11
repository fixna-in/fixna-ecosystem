"use client";

"use client";

import React from "react";
import Link from "next/link";
import { ProductAccessProvider, RequestAssistanceForm, TenantSelector } from "@fixna/product-ui";
import { platformApiOrigin } from "@/lib/sso";

export default function RequestAccessClient() {
  const apiBase = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1/localboost";
  const origin = platformApiOrigin(apiBase);

  return (
    <ProductAccessProvider apiOrigin={origin} productCode="LOCALBOOST">
      <div className="max-w-3xl mx-auto px-4 py-12">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "2rem" }}>
          <Link href="/" style={{ color: "var(--primary, #0066ff)", textDecoration: "none", fontWeight: 500 }}>
            ← Back to LocalBoost
          </Link>
          <TenantSelector />
        </div>
        <RequestAssistanceForm productCode="LOCALBOOST" productName="Fixna LocalBoost" />
      </div>
    </ProductAccessProvider>
  );
}
