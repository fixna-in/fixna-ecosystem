import type { Metadata, Viewport } from "next";
import { Inter, IBM_Plex_Mono, Instrument_Serif } from "next/font/google";
import { AppShell } from "@/components/app-shell";
import { ThemeProvider } from "@fixna/design-system";
import { themeInitScript } from "@fixna/design-system/theme";
import "@fixna/design-system/tokens.css";
import "@fixna/design-system/base.css";
import "./globals.css";
import "./product.css";
import "./workspace.css";
import "./responsive.css";
import Script from "next/script";
import { Providers } from "./providers";

const inter = Inter({ subsets: ["latin"], variable: "--font-inter", display: "swap" });
const ibmPlexMono = IBM_Plex_Mono({ subsets: ["latin"], weight: ["400", "500", "600", "700"], variable: "--font-ibm-plex-mono", display: "swap" });
const instrumentSerif = Instrument_Serif({ subsets: ["latin"], weight: ["400"], style: ["normal", "italic"], variable: "--font-instrument-serif", display: "swap" });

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
  themeColor: "#0066ff",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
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
        <ThemeProvider>
          <Providers>
            <AppShell>{children}</AppShell>
          </Providers>
        </ThemeProvider>
      </body>
    </html>
  );
}


