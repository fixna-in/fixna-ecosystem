import Link from "next/link";
import { products } from "@/content/products";
import { StatusBadge, shortProductName } from "@/components/product-card";

/**
 * Hero ecosystem console (V2): the six Fixna products as linked app
 * windows inside one platform shell, with real status and categories from
 * `content/products.ts`. Replaces the V1 ruled ledger list. Content is
 * honest (same data as /products) — no fabricated metrics or screenshots.
 */
const CHIPS: Record<string, string> = {
  localboost: "LB",
  consulting: "FC",
  "website-audit": "WA",
  "invoice-assistant": "IA",
  hospitality: "FH",
  livespark: "LS",
};

export function EcosystemConsole() {
  return (
    <div className="console" role="group" aria-label="The Fixna product ecosystem">
      <div className="console__head">
        <span className="console__dots" aria-hidden="true"><i /><i /><i /></span>
        <span className="console__title">Fixna Platform</span>
        <span className="console__count">{products.length} products</span>
      </div>

      <div className="console__body">
        {products.map((product, index) => {
          const inner = (
            <>
              <span className="console__window-top">
                <span className="console__chip" aria-hidden="true">{CHIPS[product.id] ?? "Fx"}</span>
                <StatusBadge status={product.status} />
              </span>
              <span className="console__name">{shortProductName(product.name)}</span>
              <span className="console__desc">{product.description}</span>
            </>
          );
          const className = `console__window${index === 0 ? " console__window--wide" : ""}`;
          return product.url ? (
            <a key={product.id} className={className} href={product.url} target="_blank" rel="noreferrer">
              {inner}
            </a>
          ) : (
            <span key={product.id} className={className}>{inner}</span>
          );
        })}
      </div>

      <div className="console__foot">
        <span className="console__core">
          <span className="console__core-mark" aria-hidden="true">Fx</span>
          <span className="console__core-text">
            <strong>One Fixna account</strong>
            <span>Shared identity across every product</span>
          </span>
        </span>
        <Link className="console__compare" href="/products">Compare all products <span aria-hidden="true">→</span></Link>
      </div>
    </div>
  );
}
