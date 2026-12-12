import Link from "next/link";
import { products } from "@/content/products";
import { canonicalFor } from "@/lib/canonical";
import { PageHero } from "@/components/page-hero";
import { ProductCard } from "@/components/product-card";
import { CtaBand } from "@/components/cta-band";

export const metadata = {
  title: "Products",
  description: "Explore Fixna LiveSpark, Fixna LocalBoost, Fixna Consulting, Fixna Website Audit, Fixna Invoice Assistant, and Fixna Hospitality.",
  ...canonicalFor("/products"),
};

export default function ProductsPage() {
  return (
    <>
      <PageHero
        kicker="Products"
        title="Software built for specific"
        accent="business outcomes."
        lede="Each Fixna product is a distinct, independently deployable solution — with an honest status note, so availability and integration reality are explicit before you commit."
        meta={["6 products", "Independent deployments", "Honest status notes"]}
      >
        <div className="hero-stat-card">
          <span>Live in production</span>
          <strong>{products.filter((p) => p.status === "LIVE").length} of {products.length} products</strong>
          <small>Plus Fixna Consulting in early access. Every card below states its real status.</small>
        </div>
      </PageHero>

      <section className="page-section">
        <div className="container">
          <div className="grid card-grid-3">
            {products.map((product, index) => (
              <ProductCard key={product.id} product={product} index={index} />
            ))}
          </div>
        </div>
      </section>

      <section className="page-section page-section--muted" aria-labelledby="products-why-title">
        <div className="container narrow">
          <p className="eyebrow">Why separate products</p>
          <h2 id="products-why-title">Each product <em className="accent-word">earns its place</em>.</h2>
          <p className="col-lede">
            Fixna ships focused products instead of one overloaded platform.
            Status notes make integration reality explicit before a buyer, reviewer,
            or teammate has to discover it later — if a capability is simulated or
            advisory, the card says so.
          </p>
          <p className="stack-after">
            <Link className="section-link" href="/what-we-do">How the products are built →</Link>
          </p>
        </div>
      </section>

      <CtaBand
        eyebrow="Not sure where to start?"
        title="Tell us the workflow. We’ll point you to the right product."
        description="A short conversation beats a feature matrix. Share the problem and we will tell you honestly whether a Fixna product — or a custom build — fits."
        secondaryHref="/what-we-do"
        secondaryLabel="See what we do"
        titleId="products-cta-title"
      />
    </>
  );
}
