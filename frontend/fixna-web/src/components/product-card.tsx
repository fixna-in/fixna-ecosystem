import Link from "next/link";
import type { Product } from "@/content/products";

/** Small status pill with ledger dot; colour + text (never colour alone). */
export function StatusBadge({ status }: { status: Product["status"] }) {
  const modifier =
    status === "LIVE" ? "live" : status === "COMING SOON" ? "coming-soon" : "mvp";
  return <span className={`status ${modifier}`}>{status}</span>;
}

/** Short display name for CTAs (drops the repeated "Fixna" prefix). */
export function shortProductName(name: string) {
  return name.replace(/^Fixna\s+/, "");
}

/**
 * Shared product card used on Home and /products so status, category,
 * honest status note and CTA can never drift between pages.
 */
export function ProductCard({ product, index }: { product: Product; index?: number }) {
  return (
    <article className="card card--interactive product-card">
      <div className="product-card__head">
        <span className="product-card__category">{product.category}</span>
        <StatusBadge status={product.status} />
      </div>
      {typeof index === "number" ? <span className="capability-index">{String(index + 1).padStart(2, "0")}</span> : null}
      <h3>{product.name}</h3>
      <p>{product.description}</p>
      <p className="product-card__note">{product.statusNote}</p>
      <div className="card-list">
        {product.capabilities.map((capability) => (
          <span key={capability}>{capability}</span>
        ))}
      </div>
      {product.url ? (
        <Link className="button button-primary" href={product.url} target="_blank" rel="noreferrer">
          Explore {shortProductName(product.name)} <span className="button-arrow" aria-hidden="true">→</span>
        </Link>
      ) : (
        <span className="button button-secondary" aria-disabled="true">
          Coming Soon
        </span>
      )}
    </article>
  );
}
