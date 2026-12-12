"use client";

/**
 * Shared product primitives (Phase 3.4): page header, empty/loading/error
 * states, status/severity/confidence badges, score bar, and an accessible
 * dialog. Token-driven; requires "@fixna/product-ui/styles.css" loaded.
 */
import Link from "next/link";
import { useEffect, useRef, type ReactNode } from "react";

/* ---- Consistent stroke icon set (18px, currentColor) --------------------- */
const ICON_PATHS: Record<string, ReactNode> = {
  grid: (<><rect x="3" y="3" width="7" height="7" rx="1.5" /><rect x="14" y="3" width="7" height="7" rx="1.5" /><rect x="3" y="14" width="7" height="7" rx="1.5" /><rect x="14" y="14" width="7" height="7" rx="1.5" /></>),
  building: (<><path d="M4 21V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v16" /><path d="M16 9h3a1 1 0 0 1 1 1v11" /><path d="M2 21h20" /><path d="M7 7h2M7 11h2M7 15h2" /></>),
  target: (<><circle cx="12" cy="12" r="9" /><circle cx="12" cy="12" r="5" /><circle cx="12" cy="12" r="1" fill="currentColor" /></>),
  users: (<><circle cx="9" cy="8" r="3.5" /><path d="M2.5 20c1-3.2 3.6-5 6.5-5s5.5 1.8 6.5 5" /><path d="M16 5.2a3.5 3.5 0 0 1 0 5.9M17.5 15.3c2 .7 3.4 2.2 4 4.7" /></>),
  user: (<><circle cx="12" cy="8" r="3.6" /><path d="M5 20c1.4-3.2 4-4.8 7-4.8s5.6 1.6 7 4.8" /></>),
  calendar: (<><rect x="3" y="4.5" width="18" height="17" rx="2" /><path d="M8 2.5v4M16 2.5v4M3 9.5h18" /></>),
  file: (<><path d="M6 2.5h8L19 7v15H6Z" /><path d="M14 2.5V7h5" /><path d="M9 13h6M9 17h6" /></>),
  receipt: (<><path d="M5 2.5h14V21l-2.3-1.6L14.4 21l-2.4-1.6L9.6 21l-2.3-1.6L5 21Z" /><path d="M9 8h6M9 12h6" /></>),
  globe: (<><circle cx="12" cy="12" r="9.5" /><path d="M2.5 12h19M12 2.5c2.4 2.6 3.6 5.8 3.6 9.5s-1.2 6.9-3.6 9.5c-2.4-2.6-3.6-5.8-3.6-9.5S9.6 5.1 12 2.5Z" /></>),
  search: (<><circle cx="11" cy="11" r="6.5" /><path d="m16 16 5 5" /></>),
  spark: (<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Z" />),
  shield: (<path d="M12 2.5 20 5.5v6c0 5-3.4 8.4-8 10-4.6-1.6-8-5-8-10v-6Z" />),
  chart: (<><path d="M3 3v18h18" /><path d="M7 15v3M12 10v8M17 6v12" /></>),
  inbox: (<><path d="M3 13h5l2 3h4l2-3h5" /><path d="M5 5h14a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z" /></>),
  check: (<path d="M4 12.5 9.5 18 20 6.5" />),
  alert: (<><path d="M12 3 2.5 20h19Z" /><path d="M12 10v4M12 17.2h.01" /></>),
  clock: (<><circle cx="12" cy="12" r="9.5" /><path d="M12 7v5l3.5 2" /></>),
  plus: (<path d="M12 5v14M5 12h14" />),
  arrowRight: (<><path d="M4 12h15M14 6l6 6-6 6" /></>),
  download: (<><path d="M12 3v12M7 10l5 5 5-5" /><path d="M4 20h16" /></>),
  home: (<><path d="M3 11.5 12 4l9 7.5" /><path d="M5.5 10v9.5h13V10" /></>),
  gear: (<><circle cx="12" cy="12" r="3.2" /><path d="M12 2.8v3M12 18.2v3M2.8 12h3M18.2 12h3M5.5 5.5l2.1 2.1M16.4 16.4l2.1 2.1M18.5 5.5l-2.1 2.1M7.6 16.4l-2.1 2.1" /></>),
  box: (<><path d="M12 2.5 21 7v10l-9 4.5L3 17V7l9-4.5Z" /><path d="M3 7l9 4.5L21 7" /><path d="M12 11.5V21.5" /></>),
};

export type FxIconName = keyof typeof ICON_PATHS;

export function Icon({ name, size = 18 }: { name: FxIconName; size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
      {ICON_PATHS[name]}
    </svg>
  );
}

/* ---- Page header ----------------------------------------------------------- */
export function PageHeader({ eyebrow, title, description, action }: {
  eyebrow?: string;
  title: string;
  description?: string;
  action?: ReactNode;
}) {
  const headingId = `fx-${title.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "")}`;
  return (
    <div className="fx-page-head">
      <div>
        {eyebrow ? <p className="fx-eyebrow">{eyebrow}</p> : null}
        <h1 id={headingId}>{title}</h1>
        {description ? <p className="fx-page-sub">{description}</p> : null}
      </div>
      {action ? <div style={{ display: "flex", flexWrap: "wrap", gap: "0.6rem" }}>{action}</div> : null}
    </div>
  );
}

/* ---- Empty / loading / error ---------------------------------------------- */
export function EmptyState({ title, description, actionLabel, actionHref, icon = "inbox" }: {
  title: string;
  description?: string;
  actionLabel?: string;
  actionHref?: string;
  icon?: FxIconName;
}) {
  return (
    <div className="fx-empty">
      <span className="fx-empty-glyph" aria-hidden="true"><Icon name={icon} size={22} /></span>
      <h2>{title}</h2>
      {description ? <p>{description}</p> : null}
      {actionLabel && actionHref ? <Link className="button button-primary" href={actionHref}>{actionLabel}</Link> : null}
    </div>
  );
}

export function LoadingState({ label = "Loading" }: { label?: string }) {
  return (
    <div role="status" aria-busy="true" aria-label={label}>
      <span aria-hidden="true">
        <span className="fx-skeleton" style={{ display: "block", height: "1.6rem", width: "38%", marginBottom: "0.8rem" }} />
        <span className="fx-skeleton" style={{ display: "block", height: "1rem", width: "62%", marginBottom: "0.5rem" }} />
        <span className="fx-skeleton" style={{ display: "block", height: "1rem", width: "50%" }} />
      </span>
      <span style={{ position: "absolute", width: "1px", height: "1px", overflow: "hidden", clipPath: "inset(50%)" }}>{label}…</span>
    </div>
  );
}

export function ErrorBanner({ title = "Something went wrong", message }: { title?: string; message: ReactNode }) {
  return (
    <div className="fx-alert fx-alert--error" role="alert">
      <p><strong>{title}.</strong> {message}</p>
    </div>
  );
}

/* ---- Badges (text always accompanies colour) ------------------------------- */
const STATUS_TONES: Record<string, string> = {
  ACTIVE: "positive", APPROVED: "positive", CONFIRMED: "positive", COMPLETED: "positive",
  CONVERTED: "positive", QUALIFIED: "positive", POSTED: "positive", PASS: "positive",
  FAILED: "negative", REJECTED: "negative", LOST: "negative", ERROR: "negative",
  OVERDUE: "negative", CANCELLED: "negative", CANCELED: "negative",
  PENDING: "warning", RUNNING: "warning", PROCESSING: "warning", QUEUED: "warning",
  REVIEW: "warning", PLANNED: "info",
};

export function StatusBadge({ value }: { value: string }) {
  const tone = STATUS_TONES[value.toUpperCase()] ?? "neutral";
  const label = value.toLowerCase().replace(/_/g, " ").replace(/\b\w/g, (c) => c.toUpperCase());
  return (
    <span className={`badge badge-${tone}`}>
      <span className="badge-dot" aria-hidden="true" />
      {label}
    </span>
  );
}

const SEVERITY_TONES: Record<string, string> = { HIGH: "negative", MEDIUM: "warning", LOW: "neutral", INFO: "info" };

export function SeverityBadge({ severity }: { severity: string }) {
  const upper = (severity ?? "INFO").toUpperCase();
  const tone = SEVERITY_TONES[upper] ?? "info";
  const label = upper === "MEDIUM" ? "Medium" : upper.charAt(0) + upper.slice(1).toLowerCase();
  return <span className={`badge badge-${tone}`}>{label} severity</span>;
}

/** Invoice confidence tiers mirror the backend gate (0.90 / 0.70). */
export function ConfidenceBadge({ confidence }: { confidence: number | string | null | undefined }) {
  let tier: "High" | "Review" | "Low" | "Unknown" = "Unknown";
  let tone = "neutral";
  if (confidence != null && String(confidence).trim() !== "") {
    const n = Number(confidence);
    if (Number.isFinite(n)) {
      if (n >= 0.9) { tier = "High"; tone = "positive"; }
      else if (n >= 0.7) { tier = "Review"; tone = "warning"; }
      else { tier = "Low"; tone = "negative"; }
    }
  }
  const pct = tier === "Unknown" ? null : `${Math.round(Number(confidence) * 100)}%`;
  return (
    <span className={`badge badge-${tone}`}>
      {pct ? `${tier} confidence · ${pct}` : "Confidence unknown"}
    </span>
  );
}

export function ScoreBar({ score, label }: { score: number; label: string }) {
  const clamped = Math.max(0, Math.min(100, Number.isFinite(score) ? score : 0));
  return (
    <span className="fx-scorebar" role="img" aria-label={`${label}: ${clamped} out of 100`}>
      <span style={{ width: `${clamped}%` }} />
    </span>
  );
}


/* ---- Accessible dialog (replaces window.confirm) --------------------------- */

const FOCUSABLE = 'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])';

export function Dialog({ open, onClose, title, description, children, actions }: {
  open: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  children?: ReactNode;
  actions?: ReactNode;
}) {
  const ref = useRef<HTMLDivElement>(null);
  const restoreRef = useRef<Element | null>(null);

  useEffect(() => {
    if (!open) return;
    restoreRef.current = document.activeElement;
    const node = ref.current;
    const focusables = node ? Array.from(node.querySelectorAll<HTMLElement>(FOCUSABLE)) : [];
    (focusables[0] ?? node)?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        onClose();
        return;
      }
      if (e.key !== "Tab" || !node) return;
      const items = Array.from(node.querySelectorAll<HTMLElement>(FOCUSABLE));
      if (items.length === 0) return;
      const first = items[0];
      const last = items[items.length - 1];
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
      }
    };
    document.addEventListener("keydown", onKey);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = prevOverflow;
      if (restoreRef.current instanceof HTMLElement) restoreRef.current.focus();
    };
  }, [open, onClose]);

  if (!open) return null;
  return (
    <div className="fx-dialog-overlay" onClick={onClose}>
      <div
        ref={ref}
        className="fx-dialog"
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="fx-dialog-title"
        aria-describedby={description ? "fx-dialog-desc" : undefined}
        tabIndex={-1}
        onClick={(e) => e.stopPropagation()}
      >
        <h2 id="fx-dialog-title">{title}</h2>
        {description ? <p id="fx-dialog-desc">{description}</p> : null}
        {children}
        {actions ? <div className="fx-dialog-actions">{actions}</div> : null}
      </div>
    </div>
  );
}

export function ConfirmDialog({ open, onClose, onConfirm, title, description, confirmLabel = "Confirm", busy = false }: {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: string;
  description?: string;
  confirmLabel?: string;
  busy?: boolean;
}) {
  return (
    <Dialog
      open={open}
      onClose={onClose}
      title={title}
      description={description}
      actions={
        <>
          <button type="button" className="button button-secondary" onClick={onClose} disabled={busy}>
            Cancel
          </button>
          <button type="button" className="button button-destructive" onClick={onConfirm} disabled={busy}>
            {busy ? "Working…" : confirmLabel}
          </button>
        </>
      }
    />
  );
}

