import { canonicalFor } from "@/lib/canonical";
import { PageHero } from "@/components/page-hero";
import { products } from "@/content/products";
import { shortProductName } from "@/components/product-card";
import { ContactForm } from "./contact-form";

export const metadata = {
  title: "Contact",
  description: "Start a conversation with Fixna about your product, technology, cloud, automation, or consulting requirement.",
  ...canonicalFor("/contact"),
};

export default function ContactPage() {
  return (
    <>
      <PageHero
        kicker="Contact"
        title="Tell us what you are"
        accent="building."
        lede="We will help you turn the idea, problem, or modernization requirement into a clear engineering path — what to build, what to modernize, and what to leave alone."
        meta={["Signed-in enquiry form", "Reply by email", "No obligation"]}
      >
        <div className="hero-stat-card">
          <span>Prefer email?</span>
          <strong><a href="mailto:fixnainfo@gmail.com">fixnainfo@gmail.com</a></strong>
          <small>The form keeps enquiries organised; email works just as well.</small>
        </div>
      </PageHero>

      <section className="page-section" aria-labelledby="contact-form-title">
        <div className="container contact-grid">
          <div className="contact-card">
            <p className="eyebrow">Start a conversation</p>
            <h2 id="contact-form-title">We would like to understand your requirement.</h2>
            <p>
              Share the context, constraints, and desired outcome. The same
              information works for a product enquiry, an architecture review,
              or consulting support — we route it to the right desk.
            </p>
            <dl className="contact-facts">
              <div>
                <dt>Email</dt>
                <dd><a href="mailto:fixnainfo@gmail.com">fixnainfo@gmail.com</a></dd>
              </div>
              <div>
                <dt>Products</dt>
                <dd>
                  {products.map((product, index) => (
                    <span key={product.id}>
                      {product.url ? (
                        <a href={product.url} target="_blank" rel="noreferrer">{shortProductName(product.name)}</a>
                      ) : (
                        shortProductName(product.name)
                      )}
                      {index < products.length - 1 ? " · " : ""}
                    </span>
                  ))}
                </dd>
              </div>
              <div>
                <dt>What happens next</dt>
                <dd>We reply by email with a clear engineering path — including when the honest answer is that you don’t need us for this.</dd>
              </div>
            </dl>
          </div>

          <div className="contact-card">
            <ContactForm />
          </div>
        </div>
      </section>
    </>
  );
}
