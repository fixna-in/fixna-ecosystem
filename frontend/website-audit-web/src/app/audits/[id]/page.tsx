'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { Audit, AuditCheck, fetchReportBlob, getAudit, suggestFixes } from '@/lib/website-audit-api';
import { PageHeader, LoadingState, StatusBadge, SeverityBadge, ScoreBar, Icon } from '@fixna/product-ui';
import { API_BASE } from '@/lib/api-client';
import { createCentralAuthClient } from '@/lib/sso';

function CheckRow({ check }: { check: AuditCheck }) {
  const passing = check.score >= 100;
  return (
    <li className="border-b border-border py-3">
      <div className="flex items-center justify-between gap-3">
        <span className="font-medium text-foreground">{check.checkCode}</span>
        {passing ? (
          <span className="inline-flex items-center gap-1 text-xs font-semibold text-success">
            <Icon name="check" size={14} /> Pass
          </span>
        ) : (
          <SeverityBadge severity={check.severity} />
        )}
      </div>
      <div className="mt-2 max-w-md">
        <ScoreBar score={check.score} label={check.checkCode} />
      </div>
      {check.fixHint && (
        <p className="text-sm text-muted-foreground mt-2">{check.fixHint}</p>
      )}
    </li>
  );
}

export default function AuditDetail() {
  const router = useRouter();
  const params = useParams<{ id: string }>();
  const id = params.id;
  const [audit, setAudit] = useState<Audit | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [fixes, setFixes] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setAudit(await getAudit(id));
    } catch (err: unknown) {
      const res = (err as { response?: { status?: number; data?: { message?: string } } }).response;
      if (res?.status !== 404) {
        setError(res?.data?.message || 'Failed to load audit');
      }
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    // Fully-central auth (Chunk 3): route guard probes the central session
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
        await load();
      } catch {
        if (!cancelled) router.replace('/login');
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [load, router]);

  const onDownloadReport = async () => {
    setError(null);
    try {
      const blob = await fetchReportBlob(id);
      const url = URL.createObjectURL(blob);
      const a = window.document.createElement('a');
      a.href = url;
      a.download = `audit-${id}.html`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err: unknown) {
      setError((err as Error).message || 'Report download failed');
    }
  };

  const onSuggestFixes = async () => {
    setError(null);
    setFixes(null);
    try {
      const res = await suggestFixes(id);
      setFixes(`${res.disclaimer}\n\nPriorities:\n- ${res.suggestion.priorities.join('\n- ')}`);
    } catch (err: unknown) {
      const res = (err as { response?: { data?: { message?: string; code?: string } } }).response;
      setError(res?.data?.message || res?.data?.code || 'AI fixes unavailable');
    }
  };

  const failing = audit?.checks.filter((c) => c.score < 100) ?? [];

  return (
    <div className="space-y-6">
        {loading ? (
          <LoadingState label="Loading audit" />
        ) : !audit ? (
          <p className="text-sm text-muted-foreground" role="status">Audit not found.</p>
        ) : (
          <>
            <PageHeader
              eyebrow="Audit report"
              title={audit.inputUrl}
              description={`${new Date(audit.createdAt).toLocaleString()} · Overall score ${audit.overallScore} of 100`}
              action={
                <>
                  <StatusBadge value={audit.status} />
                  <button
                    onClick={onSuggestFixes}
                    className="button button-secondary"
                  >
                    Suggest fixes (AI)
                  </button>
                  <button
                    onClick={onDownloadReport}
                    className="button button-primary"
                  >
                    <Icon name="download" size={16} /> Download report
                  </button>
                </>
              }
            />
            <div className="max-w-md">
              <ScoreBar score={audit.overallScore} label="Overall score" />
            </div>

            {audit.summary && (
              <p className="text-sm text-foreground bg-surface border border-border rounded-xl p-4">
                {audit.summary}
              </p>
            )}

            {error && <p className="text-sm text-danger">{error}</p>}
            {fixes && (
              <pre className="text-sm whitespace-pre-wrap text-foreground bg-surface-muted rounded-xl p-4">
                {fixes}
              </pre>
            )}

            <section>
              <h2 className="text-lg font-semibold text-foreground mb-2">
                Findings ({failing.length})
              </h2>
              {failing.length === 0 ? (
                <p className="text-sm text-muted-foreground">No failing checks.</p>
              ) : (
                <ul className="bg-surface border border-border rounded-xl px-4">
                  {failing.map((check) => (
                    <CheckRow key={check.id} check={check} />
                  ))}
                </ul>
              )}
            </section>
          </>
        )}
    </div>
  );
}
