import axios from 'axios';
import { API_BASE } from './api-base';

export { API_BASE };

/**
 * Cookie-only client (fully-central auth, CENTRAL_AUTH_PROGRESS.md Chunk 2).
 * The FIXNA_SESSION cookie authenticates requests; there are no module
 * Bearer tokens to attach or refresh, so a 401 simply propagates to callers
 * (auth-context / route guards redirect to login).
 */
export const apiClient = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
});

export default apiClient;
