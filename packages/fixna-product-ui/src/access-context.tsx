"use client";

import React, { createContext, useContext, useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { FixnaAuthClient } from "@fixna/auth-client";

export interface EligibleTenant {
  tenantId: string;
  tenantCode: string;
  tenantName: string;
  roleCode: string | null;
  permissions: string[];
}

export interface ProductAccessState {
  productCode: string;
  authenticated: boolean;
  discoveryAccess: boolean;
  accessState: string;
  operationalAccess: boolean;
  selectedTenantId: string | null;
  eligibleTenants: EligibleTenant[];
  permissions: string[];
  pendingRequestId: string | null;
  requiredAction: string;
}

export interface MeResponse {
  user: { id: string; name: string; email: string; createdAt: string };
  tenants: Array<{ tenantId: string; tenantCode: string; tenantName: string; status: string }>;
  productAccess: Array<{ tenantId: string; productCode: string; roleCode: string | null; entitled: boolean }>;
}

export interface ProductAccessContextType {
  status: "loading" | "error" | "ready";
  me: MeResponse | null;
  access: ProductAccessState | null;
  selectedTenantId: string | null;
  setSelectedTenantId: (tenantId: string | null) => void;
  authClient: FixnaAuthClient;
  refetch: () => void;
}

const ProductAccessContext = createContext<ProductAccessContextType | undefined>(undefined);

export function ProductAccessProvider({
  apiOrigin,
  productCode,
  initialTenantId,
  children,
}: {
  apiOrigin: string;
  productCode: string;
  initialTenantId?: string | null;
  children: React.ReactNode;
}) {
  const [selectedTenantId, setSelectedTenantId] = useState<string | null>(initialTenantId ?? null);

  const authClient = useMemo(() => new FixnaAuthClient({ apiOrigin, product: productCode }), [apiOrigin, productCode]);

  const meQuery = useQuery({
    queryKey: ["fixna", "me"],
    queryFn: () => authClient.me(),
    staleTime: 30_000,
    retry: false,
  });

  const accessQuery = useQuery({
    queryKey: ["fixna", "product-access", productCode, selectedTenantId],
    queryFn: () => authClient.productAccess(productCode, selectedTenantId ?? undefined),
    staleTime: 15_000,
    retry: false,
  });

  const status: "loading" | "error" | "ready" =
    meQuery.isLoading || accessQuery.isLoading
      ? "loading"
      : meQuery.isError && accessQuery.isError
      ? "error"
      : "ready";

  const value = useMemo(
    () => ({
      status,
      me: meQuery.data ?? null,
      access: accessQuery.data ?? null,
      selectedTenantId,
      setSelectedTenantId,
      authClient,
      refetch: () => {
        void meQuery.refetch();
        void accessQuery.refetch();
      },
    }),
    [status, meQuery.data, accessQuery.data, selectedTenantId, authClient, meQuery, accessQuery],
  );

  return <ProductAccessContext.Provider value={value}>{children}</ProductAccessContext.Provider>;
}

export function useProductAccess() {
  const ctx = useContext(ProductAccessContext);
  if (!ctx) {
    throw new Error("useProductAccess must be used within a ProductAccessProvider");
  }
  return ctx;
}
