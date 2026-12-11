import axios from 'axios';

// Consolidated platform-api serves this module under /api/v1/invoice-assistant.
// Canonical NEXT_PUBLIC_API_BASE_URL: https://<api-host>/api/v1/invoice-assistant.
// Legacy .../api and .../api/v1 values are upgraded automatically.
const MODULE_PREFIX = '/invoice-assistant';

function resolveApiBase(): string {
  const value = (
    process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080/api/v1/invoice-assistant'
  ).replace(/\/+$/, '');
  if (value.endsWith(`/v1${MODULE_PREFIX}`)) return value;
  if (value.endsWith('/v1')) return `${value}${MODULE_PREFIX}`;
  return `${value}/v1${MODULE_PREFIX}`;
}

export const API_BASE = resolveApiBase();

/**
 * Cookie-only client (fully-central auth, CENTRAL_AUTH_PROGRESS.md Chunk 4).
 * The FIXNA_SESSION cookie authenticates requests; there are no module
 * Bearer tokens to attach or refresh, so a 401 simply propagates to callers
 * (route guards redirect to login).
 */
export const apiClient = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
});

export default apiClient;
