/**
 * Client-side mirror of the server-side `returnTo` allowlist (defense in
 * depth — the backend re-validates every destination).
 *
 * Allows: roots `/`, single-slash relative paths, and absolute HTTPS URLs
 * on `fixna.in` or any `*.fixna.in` subdomain (plus http localhost for dev).
 * Everything else (external hosts, `//evil.com`, backslashes) collapses
 * to `/`.
 */
export function sanitizeReturnTo(value: string | null | undefined): string {
  if (!value) return "/";
  const candidate = value.trim();
  if (!candidate || candidate.includes("\\") || /[\u0000-\u001f]/.test(candidate)) return "/";
  if (candidate.startsWith("/") && !candidate.startsWith("//")) return candidate;
  try {
    const url = new URL(candidate);
    const host = url.hostname.toLowerCase();
    const isLocalhost = host === "localhost" || host === "127.0.0.1";
    const schemeOk = url.protocol === "https:" || (isLocalhost && url.protocol === "http:");
    const trustedHost = host === "fixna.in" || host.endsWith(".fixna.in") || isLocalhost;
    if (!schemeOk || !trustedHost) return "/";
    return url.toString();
  } catch {
    return "/";
  }
}

/** Builds the central login URL carrying a validated return destination. */
export function centralLoginUrl(returnTo: string, loginOrigin = "https://fixna.in"): string {
  const safe = sanitizeReturnTo(returnTo);
  const base = loginOrigin.replace(/\/+$/, "");
  return safe === "/" ? `${base}/login` : `${base}/login?returnTo=${encodeURIComponent(safe)}`;
}
