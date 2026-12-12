"use client";

import { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { authClient, validateSignIn, hasErrors } from "@/lib/auth-client";
import type { SignInInput } from "@/lib/auth-contract";
// Client-side mirror of the server allowlist; backend re-validates.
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

function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const rawReturnTo = searchParams.get("returnTo");
  const returnTo = sanitizeReturnTo(rawReturnTo);
  // Set when the user was redirected here by the logged-in-only contact
  // gate (?message=contact-auth-required) — explain why sign-in is needed.
  const showContactNotice = isContactAuthRequiredMessage(searchParams.get("message"));
  const authNotice = authNoticeText(searchParams.get("message"));

  // Already signed in? Skip the form and continue to the destination
  // (validated returnTo, else the portal). The session probe is the only
  // check; the backend re-validates on every protected request.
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
  const [errors, setErrors] = useState<{ email?: string; password?: string; form?: string }>({});

  function redirectAfterAuth() {
    // Explicit validated returnTo wins (product deep-links, contact gate);
    // otherwise the authenticated portal is the post-login home. The
    // backend re-validates returnTo server-side before minting the session.
    window.location.replace(resolvePostAuthRedirect(rawReturnTo));
  }

  async function handleSignIn(e: React.FormEvent) {
    e.preventDefault();
    setErrors({});
    const form = new FormData(e.currentTarget as HTMLFormElement);
    const input: SignInInput = {
      email: form.get("email") as string,
      password: form.get("password") as string,
    };
    const fieldErrors = validateSignIn(input);
    if (hasErrors(fieldErrors)) {
      setErrors(fieldErrors);
      return;
    }
    setLoading(true);
    try {
      const result = await authClient.signIn(input);
      if (result.ok) {
        redirectAfterAuth();
      } else {
        setErrors((result.errors ?? {}) as { email?: string; password?: string; form?: string });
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
    <AuthShell title="Welcome back" subtitle="Sign in to continue your Fixna account.">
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
        <span>or sign in with email</span>
      </div>

      <form onSubmit={handleSignIn} className="auth-form" noValidate>
        <div className="field">
          <label htmlFor="signin-email">Email</label>
          <input
            id="signin-email"
            type="email"
            name="email"
            placeholder="you@company.com"
            autoComplete="email"
            disabled={loading || googleLoading}
            required
            aria-invalid={errors.email ? true : undefined}
            aria-describedby={errors.email ? "signin-email-error" : undefined}
          />
          {errors.email && <span className="error-text" id="signin-email-error" role="alert">{errors.email}</span>}
        </div>
        <PasswordField
          id="signin-password"
          name="password"
          placeholder="••••••••"
          autoComplete="current-password"
          disabled={loading || googleLoading}
          invalid={Boolean(errors.password)}
          describedBy={errors.password ? "signin-password-error" : undefined}
        />
        {errors.password && <span className="error-text" id="signin-password-error" role="alert">{errors.password}</span>}
        <button
          type="submit"
          className="button button-primary auth-submit"
          disabled={loading || googleLoading}
        >
          {loading ? "Signing in…" : "Sign in"}
        </button>
        <p className="auth-switch">
          Don’t have an account?{" "}
          <Link
            href={returnTo !== "/" ? `/signup?returnTo=${encodeURIComponent(returnTo)}` : "/signup"}
            className="text-link"
          >
            Sign up
          </Link>
        </p>
      </form>
    </AuthShell>
  );
}

export default function LoginPage() {
  return (
    <Suspense fallback={null}>
      <LoginForm />
    </Suspense>
  );
}
