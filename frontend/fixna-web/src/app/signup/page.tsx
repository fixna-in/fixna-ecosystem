"use client";

import { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { authClient, validateSignUp, hasErrors } from "@/lib/auth-client";
import type { SignUpInput } from "@/lib/auth-contract";
import { sanitizeReturnTo } from "@fixna/auth-client/return-to";
import { AuthShell, AuthNotice, GoogleSignInButton } from "@/components/auth-shell";
import { PasswordField } from "@/components/password-field";
import {
  CONTACT_LOGIN_MESSAGE,
  isContactAuthRequiredMessage,
} from "@/lib/contact-access";
import {
  authNoticeText,
  resolvePostAuthRedirect,
} from "@/lib/auth-redirects";

function SignupForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const rawReturnTo = searchParams.get("returnTo");
  const returnTo = sanitizeReturnTo(rawReturnTo);
  // Set when the user was redirected here by the logged-in-only contact
  // gate (?message=contact-auth-required) — explain why sign-in is needed.
  const showContactNotice = isContactAuthRequiredMessage(searchParams.get("message"));
  const authNotice = authNoticeText(searchParams.get("message"));

  // Already signed in? Skip the form and continue to the destination.
  useEffect(() => {
    let cancelled = false;
    void authClient.getSession().then((user) => {
      if (!cancelled && user) {
        window.location.replace(resolvePostAuthRedirect(rawReturnTo));
      }
    });
    return () => {
      cancelled = true;
    };
  }, [rawReturnTo]);
  const [loading, setLoading] = useState(false);
  const [googleLoading, setGoogleLoading] = useState(false);
  const [errors, setErrors] = useState<{ name?: string; email?: string; password?: string; form?: string }>({});

  function redirectAfterAuth() {
    // Explicit validated returnTo wins; otherwise the portal is the
    // post-signup home. Backend re-validates returnTo server-side.
    window.location.replace(resolvePostAuthRedirect(rawReturnTo));
  }

  async function handleSignUp(e: React.FormEvent) {
    e.preventDefault();
    setErrors({});
    const form = new FormData(e.currentTarget as HTMLFormElement);
    const input: SignUpInput = {
      name: form.get("name") as string,
      email: form.get("email") as string,
      password: form.get("password") as string,
    };
    const fieldErrors = validateSignUp(input);
    if (hasErrors(fieldErrors)) {
      setErrors(fieldErrors);
      return;
    }
    setLoading(true);
    try {
      const result = await authClient.signUp(input);
      if (result.ok) {
        redirectAfterAuth();
      } else {
        setErrors((result.errors ?? {}) as { name?: string; email?: string; password?: string; form?: string });
      }
    } finally {
      setLoading(false);
    }
  }

  function handleGoogleSignIn() {
    setErrors((prev) => ({ ...prev, form: undefined }));
    setGoogleLoading(true);
    void authClient
      .signInWithGoogle()
      .then((res) => {
        if (!res.ok) {
          setErrors((prev) => ({ ...prev, form: res.message }));
        } else {
          redirectAfterAuth();
        }
      })
      .finally(() => setGoogleLoading(false));
  }

  return (
    <AuthShell title="Create your free account" subtitle="Create a free Fixna account to get started.">
      {showContactNotice && <AuthNotice>{CONTACT_LOGIN_MESSAGE}</AuthNotice>}
      {!showContactNotice && authNotice && <AuthNotice>{authNotice}</AuthNotice>}
      {errors.form && (
        <p className="form-error" role="alert">
          {errors.form}
        </p>
      )}

      <GoogleSignInButton
        label="Continue with Google"
        loading={googleLoading}
        disabled={loading}
        onClick={handleGoogleSignIn}
      />

      <div className="divider">
        <span>or sign up with email</span>
      </div>

      <form onSubmit={handleSignUp} className="auth-form" noValidate>
        <div className="field">
          <label htmlFor="signup-name">Name</label>
          <input
            id="signup-name"
            type="text"
            name="name"
            placeholder="Ada Lovelace"
            autoComplete="name"
            disabled={loading || googleLoading}
            required
            aria-invalid={errors.name ? true : undefined}
            aria-describedby={errors.name ? "signup-name-error" : undefined}
          />
          {errors.name && <span className="error-text" id="signup-name-error" role="alert">{errors.name}</span>}
        </div>
        <div className="field">
          <label htmlFor="signup-email">Email</label>
          <input
            id="signup-email"
            type="email"
            name="email"
            placeholder="you@company.com"
            autoComplete="email"
            disabled={loading || googleLoading}
            required
            aria-invalid={errors.email ? true : undefined}
            aria-describedby={errors.email ? "signup-email-error" : undefined}
          />
          {errors.email && <span className="error-text" id="signup-email-error" role="alert">{errors.email}</span>}
        </div>
        <PasswordField
          id="signup-password"
          name="password"
          placeholder="•••••••••"
          autoComplete="new-password"
          disabled={loading || googleLoading}
          invalid={Boolean(errors.password)}
          describedBy={errors.password ? "signup-password-error" : undefined}
        />
        {errors.password && <span className="error-text" id="signup-password-error" role="alert">{errors.password}</span>}
        <button
          type="submit"
          className="button button-primary auth-submit"
          disabled={loading || googleLoading}
        >
          {loading ? "Creating account…" : "Create account"}
        </button>
        <p className="auth-switch">
          Already have an account?{" "}
          <Link
            href={returnTo !== "/" ? `/login?returnTo=${encodeURIComponent(returnTo)}` : "/login"}
            className="text-link"
          >
            Sign in
          </Link>
        </p>
      </form>
    </AuthShell>
  );
}

export default function SignupPage() {
  return (
    <Suspense fallback={null}>
      <SignupForm />
    </Suspense>
  );
}
