import type { Metadata } from "next";
import localFont from "next/font/local";
import { PageShell } from "@/components/page-shell";
import { siteUrl } from "@/lib/site-url";
import { ThemeProvider } from "@fixna/design-system";
import { themeInitScript } from "@fixna/design-system/theme";
import Script from "next/script";
import { Analytics } from '@vercel/analytics/next';
import "@fixna/design-system/tokens.css";
import "./design-system.css";

/*
 * V2 typography: Geist Sans throughout (display -> metadata) + Geist Mono
 * for micro-labels only. Self-hosted variable woff2 (geist-font 1.10.0,
 * SIL OFL — see fonts/GEIST-LICENSE.txt) via next/font/local: zero runtime
 * CDN, no extra dependency (the workspace install cannot resolve the
 * private @fixna/auth-client package, so the font files are committed
 * with the app instead of a node_modules dependency).
 */
const geistSans = localFont({
  src: "./fonts/Geist-Variable.woff2",
  variable: "--font-geist-sans",
  weight: "100 900",
  display: "swap",
});
const geistMono = localFont({
  src: "./fonts/GeistMono-Variable.woff2",
  variable: "--font-geist-mono",
  weight: "100 900",
  display: "swap",
});

export const metadata: Metadata = {
  metadataBase: new URL(siteUrl),
  title: {
    default: "FIXNA TECH — Enterprise Architecture, Kafka, Spring Boot & GenAI Solutions",
    template: "%s | FIXNA TECH",
  },
  description:
    "FIXNA TECH builds enterprise architecture, event-driven systems with Kafka, cloud-native solutions with Spring Boot, GenAI-enabled products, and automation.",
  applicationName: "FIXNA TECH",
  keywords: ["enterprise architecture", "Kafka", "Spring Boot", "GenAI", "AI", "automation", "cloud-native"],
  authors: [{ name: "FIXNA TECH" }],
  creator: "FIXNA TECH",
  openGraph: {
    title: "FIXNA TECH — Enterprise Architecture, Kafka, Spring Boot & GenAI Solutions",
    description:
      "We build enterprise software through architecture consulting, Kafka event-driven systems, Spring Boot, GenAI, and automation.",
    url: "/",
    siteName: "FIXNA TECH",
    locale: "en_US",
    type: "website",
  },
  twitter: {
    card: "summary",
    title: "FIXNA TECH — Enterprise Architecture, Kafka, Spring Boot & GenAI Solutions",
    description:
      "We build enterprise software through architecture consulting, Kafka event-driven systems, Spring Boot, GenAI, and automation.",
  },
  icons: {
    icon: "/icon.svg",
    apple: "/apple-icon.svg",
  },
  robots: {
    index: true,
    follow: true,
  },
};

const structuredData = {
  "@context": "https://schema.org",
  "@graph": [
    {
      "@type": "Organization",
      "@id": `${siteUrl}/#organization`,
      name: "Fixna",
      url: siteUrl,
      description:
        "Technology, product engineering and AI solutions company.",
    },
    {
      "@type": "WebSite",
      "@id": `${siteUrl}/#website`,
      url: siteUrl,
      name: "Fixna",
      publisher: { "@id": `${siteUrl}/#organization` },
    },
  ],
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${geistSans.variable} ${geistMono.variable}`} suppressHydrationWarning>
      <body>
        {/* Apply the persisted/system theme before paint to avoid a flash.
            Loaded via next/script (beforeInteractive) so it is emitted into
            the initial <head> HTML and runs before hydration — a raw
            <script> rendered by React is never executed by the browser. */}
        <Script id="fixna-theme-init" strategy="beforeInteractive">
          {themeInitScript}
        </Script>
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(structuredData) }}
        />
        <ThemeProvider>
          <PageShell>{children}</PageShell>
        </ThemeProvider>
        <Analytics />
      </body>
    </html>
  );
}
