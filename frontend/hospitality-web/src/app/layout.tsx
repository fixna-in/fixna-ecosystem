import type { Metadata } from 'next';
import localFont from 'next/font/local';
import { ThemeProvider } from '@fixna/design-system';
import { themeInitScript } from '@fixna/design-system/theme';
import Script from "next/script";
import { Providers } from './providers';
import { AppShell } from '@/components/app-shell';
import '@fixna/product-ui/styles.css';
import './globals.css';

/*
 * Geist — the ecosystem typeface (Phase 3.1), matching the redesigned
 * fixna-web. Self-hosted variable woff2 (SIL OFL, see fonts/GEIST-LICENSE.txt)
 * via next/font/local: zero runtime CDN. Legacy --font-inter /
 * --font-ibm-plex-mono variables alias to Geist in tokens.css.
 */
const geistSans = localFont({
  src: './fonts/Geist-Variable.woff2',
  variable: '--font-geist-sans',
  weight: '100 900',
  display: 'swap',
});
const geistMono = localFont({
  src: './fonts/GeistMono-Variable.woff2',
  variable: '--font-geist-mono',
  weight: '100 900',
  display: 'swap',
});

export const metadata: Metadata = {
  icons: { icon: "/icon.svg", apple: "/apple-icon.svg" },
  title: 'Fixna Hospitality',
  description: 'Hospitality management platform',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" data-product="hospitality" className={`${geistSans.variable} ${geistMono.variable}`} suppressHydrationWarning>
      <body className="antialiased">
        {/* Apply the persisted/system theme before paint to avoid a flash.
            Loaded via next/script (beforeInteractive) so it is emitted into
            the initial <head> HTML and runs before hydration — a raw
            <script> rendered by React is never executed by the browser. */}
        <Script id="fixna-theme-init" strategy="beforeInteractive">
          {themeInitScript}
        </Script>
        <ThemeProvider>
          <Providers><AppShell>{children}</AppShell></Providers>
        </ThemeProvider>
      </body>
    </html>
  );
}
