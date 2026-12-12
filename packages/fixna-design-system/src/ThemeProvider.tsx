"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import {
  applyTheme,
  coercePreference,
  readStoredPreference,
  resolveTheme,
  systemTheme,
  writeStoredPreference,
  type ResolvedTheme,
  type ThemePreference,
} from "./theme";

interface ThemeContextValue {
  /** The user's chosen preference (light | dark | system). */
  preference: ThemePreference;
  /** The concrete theme currently applied (light | dark). */
  resolved: ResolvedTheme;
  /** Set an explicit preference and persist it. */
  setPreference: (preference: ThemePreference) => void;
  /** Convenience: toggle strictly between light and dark. */
  toggle: () => void;
}

const ThemeContext = createContext<ThemeContextValue | undefined>(undefined);

export interface ThemeProviderProps {
  children: ReactNode;
  /** Override the initial preference (mostly for tests/SSR). */
  defaultPreference?: ThemePreference;
}

/**
 * Provides theme state to the tree. Reads the persisted preference on mount,
 * applies the resolved theme to <html>, and follows OS changes while the
 * preference is "system". Changing the theme touches only presentation — it
 * never triggers API requests or resets application/query state.
 */
export function ThemeProvider({
  children,
  defaultPreference,
}: ThemeProviderProps) {
  // Hydration-safe initial state: the server cannot read localStorage or the
  // OS color-scheme, so it always renders the "system" defaults below. The
  // client must start from the SAME defaults — initializing state from
  // localStorage/window.matchMedia during the first client render makes the
  // hydrated tree (e.g. ThemeToggle's icon/aria-label) differ from the
  // server HTML whenever the stored/OS theme is dark, which React reports as
  // a hydration failure and regenerates the tree. The persisted/OS theme is
  // then applied in the mount effect; the no-flash inline script
  // (themeInitScript) has already set the correct data-theme on <html>
  // before first paint, so this does not reintroduce a theme flash.
  const initialPreference = defaultPreference ?? "system";
  const [preference, setPreferenceState] = useState<ThemePreference>(initialPreference);
  const [resolved, setResolved] = useState<ResolvedTheme>(() =>
    initialPreference === "system" ? "light" : initialPreference,
  );
  // True once the persisted preference has been adopted (or an explicit
  // defaultPreference is in force). The OS-following effect below must not
  // resolve while this is false: on mount, preference is still "system" and
  // resolved defaults to "light", so an OS-light machine would overwrite a
  // stored "dark" preference back to light before the adoption effect runs.
  const [preferenceAdopted, setPreferenceAdopted] = useState(
    () => initialPreference !== "system",
  );

  // Adopt the persisted preference (or an explicit default from props) once
  // mounted. Runs before the OS-following effect below and before paint of
  // interactive content because it is declared first.
  useEffect(() => {
    if (defaultPreference) {
      setResolved(resolveTheme(defaultPreference));
      setPreferenceAdopted(true);
      return;
    }
    const stored = readStoredPreference();
    setPreferenceState(stored);
    setResolved(resolveTheme(stored));
    setPreferenceAdopted(true);
  }, [defaultPreference]);

  // Apply the resolved theme whenever it changes.
  useEffect(() => {
    applyTheme(resolved);
  }, [resolved]);

  // Follow OS preference changes only while preference === "system".
  // Gated on preferenceAdopted so the initial resolve cannot clobber a
  // stored explicit preference (see the adoption effect above).
  useEffect(() => {
    if (!preferenceAdopted || preference !== "system") return;
    if (typeof window === "undefined" || !window.matchMedia) return;
    const mql = window.matchMedia("(prefers-color-scheme: dark)");
    const onChange = () => setResolved(systemTheme());
    onChange();
    mql.addEventListener("change", onChange);
    return () => mql.removeEventListener("change", onChange);
  }, [preference, preferenceAdopted]);

  const setPreference = useCallback((next: ThemePreference) => {
    const pref = coercePreference(next);
    setPreferenceState(pref);
    setResolved(resolveTheme(pref));
    writeStoredPreference(pref);
  }, []);

  const toggle = useCallback(() => {
    setPreference(resolved === "dark" ? "light" : "dark");
  }, [resolved, setPreference]);

  const value = useMemo<ThemeContextValue>(
    () => ({ preference, resolved, setPreference, toggle }),
    [preference, resolved, setPreference, toggle],
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

/** Access the current theme state. Must be used within a ThemeProvider. */
export function useTheme(): ThemeContextValue {
  const ctx = useContext(ThemeContext);
  if (ctx === undefined) {
    throw new Error("useTheme must be used within a ThemeProvider");
  }
  return ctx;
}
