/**
 * Single source of truth for the API base URL.
 *
 * `NEXT_PUBLIC_API_BASE_URL` is baked into the bundle at build time. If the
 * deployed value is missing its `http(s)://` scheme (e.g.
 * `fixna-platform-api.onrender.com/api`), the browser treats it as a *path* on
 * the web origin and every request silently goes to the wrong server
 * (`https://<web-host>/<api-host>/api/...` → 400). Normalize the value here so
 * a schemeless host is repaired instead of breaking auth.
 *
 * Consolidated platform-api serves this module under `/api/v1/hospitality`:
 * the canonical value is `https://<api-host>/api/v1/hospitality`. Legacy
 * `.../api` and `.../api/v1` values are upgraded by appending the missing
 * segments. Callers append module-relative paths (e.g. `/auth/login`).
 */
const FALLBACK = 'http://localhost:8080/api/v1/hospitality';
const MODULE_PREFIX = '/hospitality';

export function resolveApiBase(raw: string | undefined): string {
  const trimmed = (raw ?? '').trim();
  if (!trimmed) {
    return FALLBACK;
  }
  let value = trimmed.replace(/\/+$/, '');
  if (!/^https?:\/\//i.test(value)) {
    if (process.env.NODE_ENV !== 'production') {
      // eslint-disable-next-line no-console
      console.warn(
        `[api-base] NEXT_PUBLIC_API_BASE_URL is missing its scheme (value: "${trimmed}"). ` +
          `Prepending https:// — set the full URL (e.g. https://api.fixna.in/api/v1/hospitality) to silence this warning.`
      );
    }
    value = `https://${value}`;
  }
  if (value.endsWith(`/v1${MODULE_PREFIX}`)) return value;
  if (value.endsWith('/v1')) return `${value}${MODULE_PREFIX}`;
  return `${value}/v1${MODULE_PREFIX}`;
}

export const API_BASE: string = resolveApiBase(process.env.NEXT_PUBLIC_API_BASE_URL);
