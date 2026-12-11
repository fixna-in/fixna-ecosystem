import axios from "axios";
import { z } from "zod";
import { ApiErrorSchema, toApiError } from "./api-client";
import { InvoiceSchema } from "./invoices-api";
import { MeetingSchema } from "./meetings-api";
import { ProjectSchema } from "./projects-api";
import { ProposalSchema } from "./proposals-api";

/**
 * Fully-central portal auth (CENTRAL_AUTH_PROGRESS.md Chunk 7): the only
 * credential is the HttpOnly `FIXNA_SESSION` cookie issued by
 * /api/v1/platform/auth/**. The `clientId` is sent as the
 * `X-Fixna-Client-Id` hint header — an unverified hint the server re-validates
 * against the caller's ClientPortalMembership fail-closed on every request
 * (403 CLIENT_SCOPE_MISSING / NO_PORTAL_MEMBERSHIP). There are no portal
 * Bearer tokens, no refresh tokens, and nothing credential-shaped in
 * localStorage (only the non-secret clientId hint is remembered).
 */

// Consolidated platform-api serves this module under /api/v1/consulting.
const MODULE_PREFIX = "/consulting";

function resolveBaseUrl(): string {
  const raw =
    process.env.NEXT_PUBLIC_API_BASE_URL ??
    process.env.NEXT_PUBLIC_API_URL ??
    "http://localhost:8080/api/v1/consulting";
  let trimmed = raw.replace(/\/+$/, "");
  if (trimmed.endsWith(`/v1${MODULE_PREFIX}`)) return trimmed;
  if (trimmed.endsWith("/v1")) trimmed += MODULE_PREFIX;
  else trimmed += `/v1${MODULE_PREFIX}`;
  return trimmed;
}

const PORTAL_CLIENT_ID_KEY = "fixna.portal.clientId";

export const portalClient = axios.create({
  baseURL: resolveBaseUrl(),
  withCredentials: true,
  timeout: 15000,
  headers: { "Content-Type": "application/json" },
});

let portalClientId: string | null = null;

export function setPortalClientId(clientId: string | null): void {
  portalClientId = clientId;
  if (typeof window !== "undefined") {
    if (clientId) window.localStorage.setItem(PORTAL_CLIENT_ID_KEY, clientId);
    else window.localStorage.removeItem(PORTAL_CLIENT_ID_KEY);
  }
}

export function getPortalClientId(): string | null {
  if (portalClientId) return portalClientId;
  if (typeof window !== "undefined") {
    portalClientId = window.localStorage.getItem(PORTAL_CLIENT_ID_KEY);
  }
  return portalClientId;
}

portalClient.interceptors.request.use((config) => {
  const clientId = getPortalClientId();
  if (clientId) config.headers.set("X-Fixna-Client-Id", clientId);
  if (typeof crypto !== "undefined" && "randomUUID" in crypto) {
    config.headers.set("X-Request-Id", crypto.randomUUID());
  }
  return config;
});

export const PortalClientHintSchema = z.object({
  clientId: z.string().uuid(),
});

export type PortalClientHintInput = z.infer<typeof PortalClientHintSchema>;

export const PortalMeSchema = z.object({
  userId: z.string(),
  tenantId: z.string(),
  clientId: z.string(),
  clientName: z.string(),
  role: z.string(),
});

export type PortalMe = z.infer<typeof PortalMeSchema>;

export const PortalInvoiceDetailSchema = z.object({
  invoice: InvoiceSchema,
  payments: z.array(
    z.object({
      id: z.string(),
      invoiceId: z.string(),
      amount: z.union([z.string(), z.number()]).transform(String),
      currency: z.string(),
      paymentMethod: z.string(),
      reference: z.string().nullable().optional(),
      paidAt: z.string(),
      createdAt: z.string(),
    }),
  ),
});

export type PortalInvoiceDetail = z.infer<typeof PortalInvoiceDetailSchema>;

/**
 * Remember the chosen client scope (non-secret hint only). Authentication
 * itself is the central session cookie, probed via GET /portal/me.
 */
export function setPortalScope(input: PortalClientHintInput): void {
  setPortalClientId(input.clientId);
}

export function clearPortalSession(): void {
  setPortalClientId(null);
}

export async function fetchPortalMe(): Promise<PortalMe> {
  const { data } = await portalClient.get("/portal/me");
  return PortalMeSchema.parse(data);
}

export async function listPortalProjects() {
  const { data } = await portalClient.get("/portal/projects");
  return z.array(ProjectSchema).parse(data);
}

export async function listPortalProposals() {
  const { data } = await portalClient.get("/portal/proposals");
  return z.array(ProposalSchema).parse(data);
}

export async function getPortalProposal(id: string) {
  const { data } = await portalClient.get(`/portal/proposals/${id}`);
  return ProposalSchema.parse(data);
}

export async function approvePortalProposal(id: string) {
  const { data } = await portalClient.post(`/portal/proposals/${id}/approve`);
  return ProposalSchema.parse(data);
}

export async function rejectPortalProposal(id: string) {
  const { data } = await portalClient.post(`/portal/proposals/${id}/reject`);
  return ProposalSchema.parse(data);
}

export async function listPortalInvoices() {
  const { data } = await portalClient.get("/portal/invoices");
  return z.array(InvoiceSchema).parse(data);
}

export async function getPortalInvoice(id: string) {
  const { data } = await portalClient.get(`/portal/invoices/${id}`);
  return PortalInvoiceDetailSchema.parse(data);
}

export async function listPortalMeetings() {
  const { data } = await portalClient.get("/portal/meetings");
  return z.array(MeetingSchema).parse(data);
}

export { toApiError, ApiErrorSchema };
