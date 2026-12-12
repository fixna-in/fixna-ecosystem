"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import {
  PortalApiError,
  fetchProductAccess,
  fetchRegistryProducts,
  type ProductAccessState,
  type RegistryProduct,
} from "@/lib/portal-api";
import { PORTAL_PRODUCTS, type PortalProductPresentation } from "@/lib/portal-products";
import type { PortalProductCode } from "@/lib/platform-bff";

export interface PortalProductEntry {
  presentation: PortalProductPresentation;
  registry?: RegistryProduct;
  access: ProductAccessState | null;
  accessError: string | null;
}

export type PortalProductsStatus = "loading" | "ready" | "error";

/**
 * Loads the five portal products with their authoritative per-user access
 * states. Registry failures degrade to the static catalogue copy (products
 * still render); per-product access failures surface on that card only.
 * A 401 from any access probe means the session expired — the auth
 * provider's own `/me` probe handles the redirect, so we stop probing.
 */
export function usePortalProducts() {
  const [entries, setEntries] = useState<PortalProductEntry[]>(
    PORTAL_PRODUCTS.map((presentation) => ({
      presentation,
      access: null,
      accessError: null,
    })),
  );
  const [status, setStatus] = useState<PortalProductsStatus>("loading");
  const [error, setError] = useState<string | null>(null);
  const generationRef = useRef(0);

  const load = useCallback(async () => {
    const generation = ++generationRef.current;
    setStatus("loading");
    setError(null);

    let registryByCode = new Map<string, RegistryProduct>();
    try {
      const registry = await fetchRegistryProducts();
      if (Array.isArray(registry)) {
        registryByCode = new Map(registry.map((p) => [p.productCode, p]));
      }
    } catch {
      // Registry is display-only; static catalogue copy is the fallback.
    }
    if (generation !== generationRef.current) return;

    const accessResults = await Promise.allSettled(
      PORTAL_PRODUCTS.map((p) => fetchProductAccess(p.productCode as PortalProductCode)),
    );

    if (generation !== generationRef.current) return;

    let any401 = false;
    const next: PortalProductEntry[] = PORTAL_PRODUCTS.map((presentation, index) => {
      const result = accessResults[index];
      if (result.status === "fulfilled") {
        return {
          presentation,
          registry: registryByCode.get(presentation.productCode),
          access: result.value,
          accessError: null,
        };
      }
      const err = result.reason as PortalApiError | undefined;
      if (err instanceof PortalApiError && err.status === 401) any401 = true;
      return {
        presentation,
        registry: registryByCode.get(presentation.productCode),
        access: null,
        accessError:
          err instanceof PortalApiError && err.status === 401
            ? "Your session has expired. Please sign in again."
            : "Could not check access right now. Please retry.",
      };
    });

    setEntries(next);
    if (any401) {
      setStatus("error");
      setError("Your session has expired. Please sign in again.");
    } else {
      setStatus("ready");
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const reload = useCallback(() => {
    void load();
  }, [load]);

  const openCount = entries.filter((e) => e.access?.operationalAccess).length;

  return { entries, status, error, reload, openCount };
}
