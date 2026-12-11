import { z } from 'zod';
import apiClient, { API_BASE } from './api-client';
import { createCentralAuthClient } from './sso';

// --- Auth -----------------------------------------------------------------
// Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 4): login/signup go to
// /api/v1/platform/auth/** via @fixna/auth-client and set the FIXNA_SESSION
// cookie server-side; there are no module tokens to return or store.

export interface Me {
  id: string;
  email: string;
  firstName: string | null;
  lastName: string | null;
}

export async function login(input: { email: string; password: string }): Promise<void> {
  await createCentralAuthClient(API_BASE).login(input.email, input.password);
}

export async function register(input: {
  email: string;
  password: string;
  firstName?: string;
  lastName?: string;
}): Promise<void> {
  const name = [input.firstName, input.lastName].filter(Boolean).join(' ') || 'User';
  await createCentralAuthClient(API_BASE).signup(name, input.email, input.password);
}

export async function me(): Promise<Me> {
  const { data } = await apiClient.get('/me');
  const parsed = z
    .object({
      id: z.string(),
      email: z.string(),
      firstName: z.string().nullable().nullish(),
      lastName: z.string().nullable().nullish(),
    })
    .parse(data);
  return {
    id: parsed.id,
    email: parsed.email,
    firstName: parsed.firstName ?? null,
    lastName: parsed.lastName ?? null,
  };
}

// --- Documents ------------------------------------------------------------

export const InvoiceDocumentSchema = z.object({
  documentId: z.string(),
  invoiceRecordId: z.string().nullable().optional(),
  fileName: z.string(),
  sizeBytes: z.number(),
  status: z.string(),
  createdAt: z.string(),
});
export type InvoiceDocument = z.infer<typeof InvoiceDocumentSchema>;

export const DocumentPageSchema = z.object({
  content: z.array(InvoiceDocumentSchema).optional().default([]),
  page: z.number().optional().default(0),
  size: z.number().optional().default(50),
  totalElements: z.number().optional().default(0),
  totalPages: z.number().optional().default(0),
});
export type DocumentPage = z.infer<typeof DocumentPageSchema>;

export const InvoiceDocumentJobSchema = z.object({
  jobId: z.string(),
  documentId: z.string(),
  status: z.string(),
  errorCode: z.string().nullable().optional(),
  errorMessage: z.string().nullable().optional(),
  createdAt: z.string(),
});
export type InvoiceDocumentJob = z.infer<typeof InvoiceDocumentJobSchema>;

export const InvoiceFieldSchema = z.object({
  id: z.string(),
  fieldKey: z.string(),
  fieldValue: z.string().nullable().optional(),
  moneyAmount: z.union([z.string(), z.number()]).nullable().optional(),
  currency: z.string().nullable().optional(),
  confidence: z.union([z.string(), z.number()]),
  source: z.string(),
  page: z.number().nullable().optional(),
  bbox: z.record(z.string(), z.any()).nullable().optional(),
  rawSnippet: z.string().nullable().optional(),
});
export type InvoiceField = z.infer<typeof InvoiceFieldSchema>;

export const InvoiceExtractionSchema = z.object({
  extractionId: z.string(),
  documentId: z.string(),
  status: z.string(),
  methodNativePages: z.number(),
  methodOcrPages: z.number(),
  extractorVersion: z.string().nullable().optional(),
  postedInvoiceRecordId: z.string().nullable().optional(),
  createdAt: z.string(),
  fields: z.array(InvoiceFieldSchema).optional().default([]),
});
export type InvoiceExtraction = z.infer<typeof InvoiceExtractionSchema>;

export async function uploadDocument(file: File): Promise<InvoiceDocument> {
  const form = new FormData();
  form.append('file', file);
  const { data } = await apiClient.post('/invoice-documents', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000,
  });
  return InvoiceDocumentSchema.parse(data);
}

export async function listDocuments(page = 0, size = 50): Promise<DocumentPage> {
  const { data } = await apiClient.get('/invoice-documents', { params: { page, size } });
  return DocumentPageSchema.parse(data);
}

export async function getDocument(documentId: string): Promise<InvoiceDocument> {
  const { data } = await apiClient.get(`/invoice-documents/${documentId}`);
  return InvoiceDocumentSchema.parse(data);
}

export async function deleteDocument(documentId: string): Promise<void> {
  await apiClient.delete(`/invoice-documents/${documentId}`);
}

export async function startExtraction(documentId: string): Promise<InvoiceDocumentJob> {
  const { data } = await apiClient.post(`/invoice-documents/${documentId}/extract`);
  return InvoiceDocumentJobSchema.parse(data);
}

export async function getJob(jobId: string): Promise<InvoiceDocumentJob> {
  const { data } = await apiClient.get(`/invoice-jobs/${jobId}`);
  return InvoiceDocumentJobSchema.parse(data);
}

export async function getExtraction(documentId: string): Promise<InvoiceExtraction> {
  const { data } = await apiClient.get(`/invoice-documents/${documentId}/extraction`);
  return InvoiceExtractionSchema.parse(data);
}

export async function confirmField(
  documentId: string,
  fieldId: string,
  fieldValue: string
): Promise<InvoiceField> {
  const { data } = await apiClient.post(
    `/invoice-documents/${documentId}/fields/${fieldId}/confirm`,
    { fieldValue }
  );
  return InvoiceFieldSchema.parse(data);
}

export async function approveExtraction(documentId: string): Promise<InvoiceExtraction> {
  const { data } = await apiClient.post(`/invoice-documents/${documentId}/approve`);
  return InvoiceExtractionSchema.parse(data);
}

export async function rejectExtraction(documentId: string): Promise<InvoiceExtraction> {
  const { data } = await apiClient.post(`/invoice-documents/${documentId}/reject`);
  return InvoiceExtractionSchema.parse(data);
}

export async function postExtraction(documentId: string): Promise<InvoiceExtraction> {
  const { data } = await apiClient.post(`/invoice-documents/${documentId}/post`);
  return InvoiceExtractionSchema.parse(data);
}

export async function exportExtraction(
  documentId: string,
  format: 'csv' | 'json' = 'csv'
): Promise<string> {
  const { data } = await apiClient.get(`/invoice-documents/${documentId}/export`, {
    params: { format },
    responseType: 'text',
  });
  return typeof data === 'string' ? data : JSON.stringify(data);
}

/** Original bytes require the central session cookie, so fetch as a blob. */
export async function fetchDocumentBlob(documentId: string): Promise<Blob> {
  const res = await fetch(`${API_BASE}/invoice-documents/${documentId}/content`, {
    credentials: 'include',
  });
  if (!res.ok) {
    throw new Error(`Download failed (${res.status})`);
  }
  return res.blob();
}
