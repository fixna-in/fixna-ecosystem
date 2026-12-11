import type { Metadata } from "next";
import { Inter, IBM_Plex_Mono, Instrument_Serif } from "next/font/google";
import { PageShell } from "@/components/page-shell";
import { siteUrl } from "@/lib/site-url";
import { ThemeProvider } from "@fixna/design-system";
import { themeInitScript } from "@fixna/design-system/theme";
import Script from "next/script";
import { Analytics } from '@vercel/analytics/next';
import "@fixna/design-system/tokens.css";
import "./design-system.css";
import "./globals.css";

const inter = Inter({ subsets: ["latin"], variable: "--font-inter", display: "swap" });
const ibmPlexMono = IBM_Plex_Mono({ subsets: ["latin"], weight: ["400", "500", "600", "700"], variable: "--font-ibm-plex-mono", display: "swap" });
const instrumentSerif = Instrument_Serif({ subsets: ["latin"], weight: ["400"], style: ["normal", "italic"], variable: "--font-instrument-serif", display: "swap" });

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
    <html lang="en" className={`${inter.variable} ${ibmPlexMono.variable} ${instrumentSerif.variable}`} suppressHydrationWarning>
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
