"use client";

import Link from "next/link";
import { useEffect, useState } from "react";

import { CONTACT_HONEYPOT_FIELD } from "../api/contact/handler";
import {
  getSessionCached,
  invalidateSessionCache,
  loginUrlForContact,
  requireSessionForContact,
  signupUrlForContact,
} from "@/lib/contact-access";

type FormState =
  | { kind: "idle" }
  | { kind: "submitting" }
  | { kind: "success"; message: string }
  | { kind: "error"; message: string; fieldErrors?: Record<string, string> };

const FIELDS = [
  { id: "name", label: "Name", type: "text", autoComplete: "name", required: true },
  { id: "company", label: "Company", type: "text", autoComplete: "organization", required: false },
  { id: "email", label: "Email", type: "email", autoComplete: "email", required: true },
  { id: "phone", label: "Phone (optional)", type: "tel", autoComplete: "tel", required: false },
] as const;

export function ContactForm() {
  const [state, setState] = useState<FormState>({ kind: "idle" });
  // Logged-in-only gate: "checking" until the session probe resolves, then
  // either the form (active session) or the sign-in prompt. The probe runs
  // in an effect (never during render) so server and first client render
  // agree on the placeholder — no hydration mismatch.
  const [sessionState, setSessionState] = useState<"checking" | "signed-in" | "signed-out">("checking");

  useEffect(() => {
    let cancelled = false;
    void getSessionCached().then((user) => {
      if (!cancelled) setSessionState(user ? "signed-in" : "signed-out");
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const submitting = state.kind === "submitting";

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    setState({ kind: "submitting" });

    try {
      const response = await fetch("/api/contact", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name: data.get("name"),
          company: data.get("company"),
          email: data.get("email"),
          phone: data.get("phone"),
          requirement: data.get("requirement"),
          // Read the trap from FormData (not React state) so password
          // managers that bypass React events are handled consistently.
          [CONTACT_HONEYPOT_FIELD]: data.get(CONTACT_HONEYPOT_FIELD),
        }),
      });
      const payload = (await response.json().catch(() => ({}))) as {
        ok?: boolean;
        code?: string;
        message?: string;
        errors?: Record<string, string>;
      };
      if (response.ok && payload.ok) {
        setState({ kind: "success", message: payload.message ?? "Your enquiry has been recorded." });
        form.reset();
        return;
      }
      if (response.status === 401 || payload.code === "AUTH_REQUIRED") {
        // Session expired between page load and submit (or was revoked):
        // drop the cached probe and send the user to sign in; returnTo
        // brings them back to this form afterwards.
        invalidateSessionCache();
        void requireSessionForContact();
        return;
      }
      setState({
        kind: "error",
        message: payload.message ?? "Something went wrong. Please try again or email fixnainfo@gmail.com.",
        fieldErrors: payload.errors,
      });
    } catch {
      setState({
        kind: "error",
        message: "We could not reach the server. Please try again or email fixnainfo@gmail.com.",
      });
    }
  }

  if (sessionState === "checking") {
    return (
      <div className="contact-gate" role="status" aria-busy="true">
        <p>Checking your sign-in session…</p>
      </div>
    );
  }

  if (sessionState === "signed-out") {
    return (
      <div className="contact-gate" role="status">
        <h2>Sign in to contact us</h2>
        <p>
          Only signed-in users can use the contact form. Please log in with
          your Fixna account first — after signing in you will be brought
          straight back here to send your enquiry.
        </p>
        <div className="cta-actions">
          <Link className="button button-primary" href={loginUrlForContact()}>
            Log in
          </Link>
          <Link className="button button-secondary" href={signupUrlForContact()}>
            Sign up
          </Link>
        </div>
        <p className="form-note">
          Prefer email? <a href="mailto:fixnainfo@gmail.com">fixnainfo@gmail.com</a>.
        </p>
      </div>
    );
  }

  if (state.kind === "success") {
    return (
      <div className="contact-success" role="status">
        <h2>Enquiry recorded</h2>
        <p>{state.message}</p>
        <p className="form-note">
          Need to add something? Email <a href="mailto:fixnainfo@gmail.com">fixnainfo@gmail.com</a>.
        </p>
      </div>
    );
  }

  return (
    <form className="contact-form" onSubmit={handleSubmit} noValidate>
      {FIELDS.map((field) => {
        const error = state.kind === "error" ? state.fieldErrors?.[field.id] : undefined;
        const errorId = `${field.id}-error`;
        return (
          <div className="field" key={field.id}>
            <label htmlFor={field.id}>{field.label}</label>
            <input
              id={field.id}
              name={field.id}
              type={field.type}
              autoComplete={field.autoComplete}
              required={field.required}
              aria-invalid={error ? true : undefined}
              aria-describedby={error ? errorId : undefined}
            />
            {error ? (
              <p className="field-error" id={errorId} role="alert">
                {error}
              </p>
            ) : null}
          </div>
        );
      })}
      <div className="field">
        <label htmlFor="requirement">Requirement</label>
        <textarea
          id="requirement"
          name="requirement"
          required
          aria-invalid={
            state.kind === "error" && state.fieldErrors?.["requirement"] ? true : undefined
          }
          aria-describedby={
            state.kind === "error" && state.fieldErrors?.["requirement"]
              ? "requirement-error"
              : "requirement-hint"
          }
          placeholder="Tell us what you are building, modernizing, or automating."
        />
        <p className="form-note" id="requirement-hint">
          A few sentences is enough — context, constraints, and the outcome you want.
        </p>
        {state.kind === "error" && state.fieldErrors?.["requirement"] ? (
          <p className="field-error" id="requirement-error" role="alert">
            {state.fieldErrors["requirement"]}
          </p>
        ) : null}
      </div>
      {/* Honeypot — hidden from real users; bots fill it and are dropped.
          The obscure name defeats browser autofill / password managers that
          filled the previous `companyWebsite` trap with a stored URL. */}
      <div className="hp-field" aria-hidden="true">
        <label htmlFor={CONTACT_HONEYPOT_FIELD}>Leave this field empty</label>
        <input
          id={CONTACT_HONEYPOT_FIELD}
          name={CONTACT_HONEYPOT_FIELD}
          type="text"
          tabIndex={-1}
          autoComplete="new-password"
          spellCheck={false}
        />
      </div>
      <button className="button button-primary" type="submit" disabled={submitting}>
        {submitting ? "Sending…" : "Send Requirement"}
      </button>
      {state.kind === "error" ? (
        <p className="field-error" role="alert">
          {state.message}
        </p>
      ) : null}
      <p className="form-note">
        Your enquiry is recorded securely and we reply by email. Prefer email?{" "}
        <a href="mailto:fixnainfo@gmail.com">fixnainfo@gmail.com</a>.
      </p>
    </form>
  );
}
