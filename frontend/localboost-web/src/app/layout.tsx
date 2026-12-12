import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import { AppShell } from "@/components/app-shell";
import { ThemeProvider } from "@fixna/design-system";
import { themeInitScript } from "@fixna/design-system/theme";
import "@fixna/design-system/tokens.css";
import "@fixna/design-system/base.css";
import "@fixna/product-ui/styles.css";
import "./globals.css";
import "./product.css";
import "./workspace.css";
import "./responsive.css";
import Script from "next/script";
import { Providers } from "./providers";

/*
 * Geist — the ecosystem typeface (Phase 3.1), matching the redesigned
 * fixna-web. Self-hosted variable woff2 (SIL OFL, see fonts/GEIST-LICENSE.txt)
 * via next/font/local: zero runtime CDN. The legacy --font-inter /
 * --font-ibm-plex-mono variables are aliased to Geist so any older token
 * references keep resolving; --font-instrument-serif is intentionally NOT
 * loaded — product headings are sans.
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
  title: "FIXNA TECH LocalBoost",
  description:
    "Enterprise architecture, Kafka, Spring Boot, GenAI and local advertising orchestration.",
  applicationName: "FIXNA TECH LocalBoost",
  icons: {
    icon: "/icon.svg",
    apple: "/apple-icon.svg",
  },
};

export const viewport: Viewport = {
  themeColor: "#b64d2e",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" data-product="localboost" className={`${geistSans.variable} ${geistMono.variable}`} suppressHydrationWarning>
      <body>
        {/* Apply the persisted/system theme before paint to avoid a flash.
            Loaded via next/script (beforeInteractive) so it is emitted into
            the initial <head> HTML and runs before hydration — a raw
            <script> rendered by React is never executed by the browser. */}
        <Script id="fixna-theme-init" strategy="beforeInteractive">
          {themeInitScript}
        </Script>
        <ThemeProvider>
          <Providers>
            <AppShell>{children}</AppShell>
          </Providers>
        </ThemeProvider>
      </body>
    </html>
  );
}


