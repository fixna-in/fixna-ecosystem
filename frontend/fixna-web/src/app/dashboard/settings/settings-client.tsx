"use client";

import { useCallback, useEffect, useState } from "react";
import { useTheme, THEME_PREFERENCES, type ThemePreference } from "@fixna/design-system";
import {
  PortalApiError,
  fetchSessions,
  logoutAll,
  revokeSession,
  type SessionView,
} from "@/lib/portal-api";
import { usePortalAuth, formatDateTime } from "@/components/portal/portal-auth";

const THEME_LABELS: Record<ThemePreference, string> = {
  light: "Light",
  dark: "Dark",
  system: "System (follow device)",
};

/**
 * Account Settings (portal) — only controls backed by real persistence:
 * - Theme: the design-system preference stored in this browser
 *   (`fixna.theme`), applied immediately across the site and portal.
 * - Active sessions: the user's own central sessions from
 *   `GET /platform/auth/sessions`, with per-session revoke and
 *   sign-out-everywhere (both server-side revocations).
 * Identity fields themselves are read-only (see My Profile).
 */
export function SettingsClient() {
  const { preference, resolved, setPreference } = useTheme();
  const { logout } = usePortalAuth();
  const [sessions, setSessions] = useState<SessionView[] | null>(null);
  const [sessionsError, setSessionsError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [confirmAll, setConfirmAll] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);

  const loadSessions = useCallback(async () => {
    setSessionsError(null);
    try {
      const data = await fetchSessions();
      setSessions(Array.isArray(data) ? data : []);
    } catch (err) {
      setSessionsError(
        err instanceof PortalApiError && err.status === 401
          ? "Your session has expired. Please sign in again."
          : "Could not load active sessions right now.",
      );
    }
  }, []);

  useEffect(() => {
    void loadSessions();
  }, [loadSessions]);

  async function handleRevoke(session: SessionView) {
    if (busyId) return;
    setBusyId(session.sessionId);
    setFeedback(null);
    try {
      await revokeSession(session.sessionId);
      if (session.current) {
        await logout();
        return;
      }
      setFeedback("That session was signed out.");
      await loadSessions();
    } catch (err) {
      setFeedback(
        err instanceof PortalApiError
          ? err.message
          : "Could not sign out that session. Please try again.",
      );
    } finally {
      setBusyId(null);
    }
  }

  async function handleLogoutAll() {
    if (busyId) return;
    setBusyId("all");
    setFeedback(null);
    try {
      await logoutAll();
      await logout();
    } catch (err) {
      setFeedback(
        err instanceof PortalApiError
          ? err.message
          : "Could not sign out everywhere. Please try again.",
      );
      setBusyId(null);
    }
  }

  return (
    <div className="portal-page">
      <header className="portal-page-head">
        <p className="eyebrow">Account Settings</p>
        <h1>Settings</h1>
        <p className="portal-page-sub">
          Preferences that persist, and security controls backed by your
          real central sessions.
        </p>
      </header>

      <section className="portal-panel" aria-labelledby="settings-theme-title">
        <h2 id="settings-theme-title">Appearance</h2>
        <p className="portal-panel-sub">
          Theme preference - saved in this browser and applied to both the
          public site and this portal. Currently showing:{" "}
          <strong>{THEME_LABELS[preference]}</strong> ({resolved}).
        </p>
        <div className="portal-theme-options" role="radiogroup" aria-label="Theme preference">
          {THEME_PREFERENCES.map((option) => (
            <label key={option} className="portal-theme-option">
              <input
                type="radio"
                name="portal-theme"
                value={option}
                checked={preference === option}
                onChange={() => setPreference(option)}
              />
              <span>{THEME_LABELS[option]}</span>
            </label>
          ))}
        </div>
      </section>

      <section className="portal-panel" aria-labelledby="settings-sessions-title">
        <h2 id="settings-sessions-title">Active sessions</h2>
        <p className="portal-panel-sub">
          Every device signed in to your Fixna account. Signing a session
          out revokes it on the server immediately - use this if you ever
          lose a device.
        </p>

        {feedback ? (
          <p className="portal-inline-alert portal-inline-alert--success" role="status">{feedback}</p>
        ) : null}
        {sessionsError ? (
          <p className="portal-inline-alert portal-inline-alert--error" role="alert">{sessionsError}</p>
        ) : null}

        {sessions === null && !sessionsError ? (
          <p role="status" aria-busy="true">Loading sessions...</p>
        ) : sessions && sessions.length === 0 ? (
          <p className="portal-panel-sub">No active sessions were returned for this account.</p>
        ) : (
          <ul className="portal-session-list">
            {(sessions ?? []).map((session) => (
              <li key={session.sessionId}>
                <span className="portal-session-meta">
                  <strong>{session.current ? "This device (current session)" : "Signed-in session"}</strong>
                  <small>
                    Started {formatDateTime(session.createdAt)} - Last active {formatDateTime(session.lastActivityAt)} - Expires {formatDateTime(session.expiresAt)}
                    {session.ipAddress ? ` - IP ${session.ipAddress}` : ""}
                  </small>
                </span>
                <button type="button" className="button button-secondary" disabled={busyId !== null} onClick={() => void handleRevoke(session)}>
                  {busyId === session.sessionId ? "Signing out..." : session.current ? "Sign out this device" : "Sign out"}
                </button>
              </li>
            ))}
          </ul>
        )}

        <div className="portal-settings-danger">
          <h3>Sign out everywhere</h3>
          <p className="portal-panel-sub">
            Revokes every session for this account on every device and
            returns you to the sign-in page.
          </p>
          {confirmAll ? (
            <div className="portal-alert-actions">
              <button type="button" className="button button-primary" disabled={busyId !== null} onClick={() => void handleLogoutAll()}>
                {busyId === "all" ? "Signing out everywhere..." : "Yes, sign out everywhere"}
              </button>
              <button type="button" className="button button-secondary" disabled={busyId !== null} onClick={() => setConfirmAll(false)}>
                Cancel
              </button>
            </div>
          ) : (
            <button type="button" className="button button-secondary" onClick={() => setConfirmAll(true)}>
              Sign out everywhere
            </button>
          )}
        </div>
      </section>
    </div>
  );
}

