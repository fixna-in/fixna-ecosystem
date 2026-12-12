"use client";

import { useState } from "react";

/**
 * Password input with a visibility toggle (V2). Presentation only — the
 * surrounding form keeps its existing submit/validation behaviour. There
 * is intentionally NO "forgot password" link: no such flow/contract
 * exists in this repo (see docs/fixna-web-redesign-v2-progress.md).
 */
export function PasswordField({
  id,
  name,
  placeholder,
  autoComplete,
  disabled,
  required = true,
  invalid,
  describedBy,
  label = "Password",
}: {
  id: string;
  name: string;
  placeholder?: string;
  autoComplete?: string;
  disabled?: boolean;
  required?: boolean;
  invalid?: boolean;
  describedBy?: string;
  label?: string;
}) {
  const [visible, setVisible] = useState(false);
  return (
    <div className="field">
      <div className="field__row">
        <label htmlFor={id}>{label}</label>
        <button
          type="button"
          className="field__toggle"
          aria-pressed={visible}
          aria-label={visible ? "Hide password" : "Show password"}
          disabled={disabled}
          onClick={() => setVisible((v) => !v)}
        >
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            {visible ? (
              <path d="M3 3l18 18M10.6 6.2A9.8 9.8 0 0 1 12 6c5 0 8.5 6 8.5 6a17 17 0 0 1-2.3 2.9M6.6 6.9A16.6 16.6 0 0 0 3.5 12S7 18 12 18c1.2 0 2.4-.3 3.4-.8" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
            ) : (
              <>
                <path d="M2.5 12S6 5.5 12 5.5c2 0 3.7.8 5.2 2M21.5 12S18 18.5 12 18.5c-2 0-3.7-.8-5.2-2M9.9 9.9a3 3 0 0 0 4.2 4.2" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
                <circle cx="12" cy="12" r="3" stroke="currentColor" strokeWidth="1.7" />
              </>
            )}
          </svg>
          <span>{visible ? "Hide" : "Show"}</span>
        </button>
      </div>
      <input
        id={id}
        type={visible ? "text" : "password"}
        name={name}
        placeholder={placeholder}
        autoComplete={autoComplete}
        disabled={disabled}
        required={required}
        aria-invalid={invalid || undefined}
        aria-describedby={describedBy}
      />
    </div>
  );
}
