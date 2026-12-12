import Link from "next/link";
import { FixnaBrandMark } from "@/components/brand-mark";
import { ContactLink } from "@/components/contact-link";
import { products } from "@/content/products";
import { StatusBadge, shortProductName } from "@/components/product-card";

export function Footer() {
  return (
    <footer className="site-footer">
      <div className="container footer-grid footer-grid--six">
        <div>
          <Link className="brand footer-brand" href="/" aria-label="FIXNA TECH home">
            <FixnaBrandMark width={34} height={34} />
            <span className="brand-wordmark"><span>FIXNA TECH</span></span>
          </Link>
          <p className="footer-description">
            Fixna is a technology and product engineering company building modern
            software, AI-powered solutions and intelligent automation for real
            business problems.
          </p>
          <p className="footer-tagline">Product Engineering · AI & GenAI · Cloud & Automation</p>
        </div>

        <nav aria-label="Company">
          <h2>Company</h2>
          <ul className="footer-nav">
            <li><Link href="/about">About</Link></li>
            <li><Link href="/industries">Industries</Link></li>
            <li><Link href="/login">Login</Link></li>
            <li><Link href="/signup">Sign up</Link></li>
          </ul>
        </nav>

        <nav aria-label="Products">
          <h2>Products</h2>
          <ul className="footer-nav">
            {products.map((product) => (
              <li key={product.id}>
                {product.url ? (
                  <a href={product.url} target="_blank" rel="noreferrer">
                    {shortProductName(product.name)} <span className="footer-ext" aria-hidden="true">↗</span>
                  </a>
                ) : (
                  <span>{shortProductName(product.name)}</span>
                )}
                <StatusBadge status={product.status} />
              </li>
            ))}
            <li><Link href="/products">All products →</Link></li>
          </ul>
        </nav>

        <nav aria-label="Services">
          <h2>Services</h2>
          <ul className="footer-nav">
            <li><Link href="/what-we-do">All services</Link></li>
            <li><Link href="/what-we-do#product-application-engineering">Product Engineering</Link></li>
            <li><Link href="/what-we-do#ai-genai-engineering">AI & GenAI Engineering</Link></li>
            <li><Link href="/what-we-do#intelligent-automation">Intelligent Automation</Link></li>
            <li><Link href="/what-we-do#cloud-platform-engineering">Cloud & Platform</Link></li>
            <li><Link href="/consulting">Consulting services</Link></li>
          </ul>
        </nav>

        <nav aria-label="Technology">
          <h2>Technology</h2>
          <ul className="footer-nav">
            <li><Link href="/technology">Technology stack</Link></li>
            <li><Link href="/industries">Industries</Link></li>
            <li><Link href="/products">Products</Link></li>
          </ul>
        </nav>

        <nav aria-label="Contact and legal">
          <h2>Contact &amp; Legal</h2>
          <ul className="footer-nav">
            <li><ContactLink>Contact</ContactLink></li>
            <li><a href="mailto:fixnainfo@gmail.com">fixnainfo@gmail.com</a></li>
            <li><Link href="/privacy-policy">Privacy Policy</Link></li>
            <li><Link href="/terms">Terms</Link></li>
            <li><ContactLink>Start a conversation</ContactLink></li>
          </ul>
        </nav>
      </div>


      <div className="container footer-bottom">
        <p>© {new Date().getFullYear()} FIXNA TECH. All rights reserved.</p>
        <div className="footer-links">
          <Link href="/privacy-policy">Privacy Policy</Link>
          <Link href="/terms">Terms</Link>
        </div>
      </div>
    </footer>
  );
}
