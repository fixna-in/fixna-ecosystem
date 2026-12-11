import axios, { AxiosError } from "axios";
import { z } from "zod";

/**
 * Versioned API client. All server communication goes through here so
 * request-id propagation and the standard error envelope stay consistent.
 */
const MODULE_PREFIX = "/localboost";

function resolveBaseUrl(): string {
  const raw =
    process.env.NEXT_PUBLIC_API_BASE_URL ??
    process.env.NEXT_PUBLIC_API_URL ??
    "http://localhost:8080/api/v1/localboost";
  let trimmed = raw.replace(/\/+$/, "");
  if (trimmed.endsWith(`/v1${MODULE_PREFIX}`)) return trimmed;
  if (trimmed.endsWith("/v1")) trimmed += MODULE_PREFIX;
  else trimmed += `/v1${MODULE_PREFIX}`;
  return trimmed;
}

export const API_BASE = resolveBaseUrl();

export const ApiErrorSchema = z.object({
  timestamp: z.string(),
  status: z.number(),
  code: z.string(),
  message: z.string(),
  path: z.string().nullable().optional(),
  requestId: z.string().nullable().optional(),
});

export type ApiError = z.infer<typeof ApiErrorSchema>;

export function toApiError(error: unknown): ApiError {
  const axiosError = error as AxiosError<unknown>;
  const parsed = ApiErrorSchema.safeParse(axiosError.response?.data);
  if (parsed.success) return parsed.data;
  if (axiosError.response) {
    return {
      timestamp: new Date().toISOString(),
      status: axiosError.response.status,
      code: "REQUEST_FAILED",
      message: axiosError.message,
    };
  }
  return {
    timestamp: new Date().toISOString(),
    status: 0,
    code: "NETWORK_ERROR",
    message: "Unable to reach the Fixna API",
  };
}

export const apiClient = axios.create({
  baseURL: API_BASE,
  // Cookie-only client (fully-central auth, CENTRAL_AUTH_PROGRESS.md Chunk 5).
  // The FIXNA_SESSION cookie authenticates requests; there are no module
  // Bearer tokens to attach or refresh, so a 401 simply propagates to callers.
  withCredentials: true,
  timeout: 15000,
  headers: { "Content-Type": "application/json" },
});

apiClient.interceptors.request.use((config) => {
  if (typeof crypto !== "undefined" && "randomUUID" in crypto) {
    config.headers.set("X-Request-Id", crypto.randomUUID());
  }
  return config;
});

export default apiClient;


