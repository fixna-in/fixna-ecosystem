"use client";

import { Suspense, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { authClient, validateSignUp, hasErrors } from "@/lib/auth-client";
import type { SignUpInput } from "@/lib/auth-contract";
import { sanitizeReturnTo } from "@fixna/auth-client/return-to";

function SignupForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const returnTo = sanitizeReturnTo(searchParams.get("returnTo"));
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<{ name?: string; email?: string; password?: string; form?: string }>({});

  async function handleSignUp(e: React.FormEvent) {
    e.preventDefault();
    setErrors({});
    setLoading(true);
    try {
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
      const result = await authClient.signUp(input);
      if (result.ok) {
        if (returnTo !== "/") {
          window.location.assign(returnTo);
        } else {
          router.push("/");
          router.refresh();
        }
      } else {
        setErrors((result.errors ?? {}) as { name?: string; email?: string; password?: string; form?: string });
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page">
      <nav className="container auth-header-nav">
        <Link href="/" className="brand-link">
          <svg width="28" height="28" viewBox="0 0 32 32" fill="none" role="img" aria-label="Fixna">
            <rect width="32" height="32" rx="7.5" fill="#1c1917"/>
            <rect x="13.6" y="7.8" width="5" height="16.4" rx="2.4" fill="#fbfaf9"/>
            <rect x="17.4" y="7.8" width="6.8" height="4.7" rx="2.3" fill="#fbfaf9"/>
            <rect x="17.4" y="14.45" width="4.4" height="4.7" rx="2.2" fill="#fbfaf9"/>
            <circle cx="23.6" cy="22.2" r="2.3" fill="#e07050"/>
          </svg>
          <span className="brand-wordmark">Fixna</span>
        </Link>
        <div className="auth-nav-actions">
          <Link href="/" className="ghost-link">Back to home</Link>
        </div>
      </nav>

      <main className="auth-main container">
        <div className="auth-card">
          <h2 className="auth-heading">Create your Fixna account</h2>
          <p className="auth-sub">Track your progress across every AI engineering track.</p>

          <button
            type="button"
            className="oauth-button"
            disabled={loading}
            onClick={() => {
              void authClient.signInWithGoogle().then((res: any) => {
                if (!res.ok) {
                  setErrors((prev) => ({ ...prev, form: res.message }));
                } else if (returnTo !== "/") {
                  window.location.assign(returnTo);
                } else {
                  router.push("/");
                  router.refresh();
                }
              });
            }}
          >
            <span className="oauth-icon">G</span>
            Sign up with Google
          </button>

          <div className="divider"><span>or sign up with email</span></div>

          <form onSubmit={handleSignUp} className="auth-form">
            <div className="field">
              <label htmlFor="signup-name">Full name</label>
              <input id="signup-name" type="text" name="name" placeholder="Ada Lovelace" disabled={loading} required />
              {errors.name && <span className="error-text">{errors.name}</span>}
            </div>
            <div className="field">
              <label htmlFor="signup-email">Email address</label>
              <input id="signup-email" type="email" name="email" placeholder="you@company.com" disabled={loading} required />
              {errors.email && <span className="error-text">{errors.email}</span>}
            </div>
            <div className="field">
              <label htmlFor="signup-password">Password</label>
              <input id="signup-password" type="password" name="password" placeholder="••••••••" disabled={loading} required />
              {errors.password && <span className="error-text">{errors.password}</span>}
            </div>
            <button type="submit" className="button button-primary auth-submit" disabled={loading}>
              {loading ? "Creating account…" : "Sign Up"}
            </button>
            {errors.form && <p className="form-error">{errors.form}</p>}
            <p className="auth-switch">
              Already have an account?{" "}
              <Link href={returnTo !== "/" ? `/login?returnTo=${encodeURIComponent(returnTo)}` : "/login"} className="text-link">Login</Link>
            </p>
          </form>
        </div>
      </main>
    </div>
  );
}

export default function SignupPage() {
  return (
    <Suspense fallback={null}>
      <SignupForm />
    </Suspense>
  );
}
