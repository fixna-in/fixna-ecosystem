'use client';

import { ChangeEvent, useCallback, useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import {
  InvoiceDocument,
  deleteDocument,
  listDocuments,
  uploadDocument,
} from '@/lib/invoice-api';
import { formatBytes } from '@/lib/display';
import { PageHeader, EmptyState, LoadingState, StatusBadge, ConfirmDialog, ErrorBanner } from '@fixna/product-ui';
import { API_BASE } from '@/lib/api-client';
import { createCentralAuthClient } from '@/lib/sso';

export default function Dashboard() {
  const router = useRouter();
  const [documents, setDocuments] = useState<InvoiceDocument[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<InvoiceDocument | null>(null);
  const [deleting, setDeleting] = useState(false);
  const fileRef = useRef<HTMLInputElement | null>(null);

  const refresh = useCallback(async () => {
    try {
      const page = await listDocuments(0, 50);
      setDocuments(page.content);
    } catch (err: unknown) {
      const res = (err as { response?: { data?: { message?: string } } }).response;
      setError(res?.data?.message || 'Failed to load documents');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    // Fully-central auth (Chunk 4): route guard probes the central session
    // (FIXNA_SESSION cookie) instead of a stored module token.
    let cancelled = false;
    (async () => {
      try {
        const sess = await createCentralAuthClient(API_BASE).me();
        if (cancelled) return;
        if (!sess) {
          router.replace('/login');
          return;
        }
        await refresh();
      } catch {
        if (!cancelled) router.replace('/login');
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [refresh, router]);

  const onUpload = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setError(null);
    setNotice(null);
    setUploading(true);
    try {
      const doc = await uploadDocument(file);
      setNotice(`Uploaded ${doc.fileName}. Open it to extract fields.`);
      await refresh();
    } catch (err: unknown) {
      const res = (err as { response?: { data?: { message?: string; code?: string } } }).response;
      setError(res?.data?.message || res?.data?.code || 'Upload failed');
    } finally {
      setUploading(false);
      if (fileRef.current) fileRef.current.value = '';
    }
  };

  const onDelete = async (doc: InvoiceDocument) => {
    setError(null);
    setDeleting(true);
    try {
      await deleteDocument(doc.documentId);
      setPendingDelete(null);
      await refresh();
    } catch (err: unknown) {
      const res = (err as { response?: { data?: { message?: string } } }).response;
      setError(res?.data?.message || 'Delete failed');
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-8">
        <PageHeader
          eyebrow="Document intelligence"
          title="Invoice documents"
          description="Upload a PDF, extract structured fields, review confidence, then approve or export."
        />
        {error ? (
          <ErrorBanner title="Could not complete the action" message={error} />
        ) : null}
        <section className="bg-surface border border-border rounded-xl p-6">
          <h2 className="text-lg font-semibold text-foreground mb-1">Upload a document</h2>
          <p className="text-sm text-muted-foreground mb-4">
            PDF only, up to 10 MB. Files stay private and are only served back to your workspace.
          </p>
          <input
            ref={fileRef}
            type="file"
            accept="application/pdf"
            onChange={onUpload}
            disabled={uploading}
            className="block w-full text-sm text-foreground file:mr-4 file:py-2 file:px-4 file:rounded-lg file:border-0 file:font-medium file:bg-primary file:text-primary-foreground disabled:opacity-50"
          />
          {uploading && <p className="mt-3 text-sm text-muted-foreground" role="status" aria-busy="true">Uploading…</p>}
          {notice && <p className="mt-3 text-sm text-success" role="status">{notice}</p>}
        </section>

        <section>
          <h2 className="text-lg font-semibold text-foreground mb-4">Documents</h2>
          {loading ? (
            <LoadingState label="Loading documents" />
          ) : documents.length === 0 ? (
            <EmptyState
              icon="receipt"
              title="No documents yet"
              description="Upload a PDF above to extract reviewable invoice fields."
            />
          ) : (
            <ul className="divide-y divide-border bg-surface border border-border rounded-xl">
              {documents.map((doc) => (
                <li key={doc.documentId} className="flex items-center justify-between px-4 py-3">
                  <div className="min-w-0">
                    <Link
                      href={`/documents/${doc.documentId}`}
                      className="font-medium text-foreground hover:underline"
                    >
                      {doc.fileName}
                    </Link>
                    <p className="text-xs text-muted-foreground flex items-center gap-2 flex-wrap">
                      <span>{formatBytes(doc.sizeBytes)}</span>
                      <StatusBadge value={doc.status} />
                    </p>
                  </div>
                  <div className="flex items-center gap-3 shrink-0">
                    <Link
                      href={`/documents/${doc.documentId}`}
                      className="text-sm text-link hover:underline"
                    >
                      Review
                    </Link>
                    <button
                      onClick={() => setPendingDelete(doc)}
                      className="text-sm text-danger hover:underline"
                    >
                      Delete
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <ConfirmDialog
          open={pendingDelete !== null}
          onClose={() => setPendingDelete(null)}
          onConfirm={() => {
            if (pendingDelete) void onDelete(pendingDelete);
          }}
          title="Delete this document?"
          description={pendingDelete ? `Delete ${pendingDelete.fileName}? This removes the file and its extracted data. This cannot be undone.` : undefined}
          confirmLabel="Delete document"
          busy={deleting}
        />
    </div>
  );
}
