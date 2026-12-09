export type AuthUser = {
  id: string;
  name: string;
  email: string;
  createdAt: string;
};

export type SignUpInput = {
  name: string;
  email: string;
  password: string;
};

export type SignInInput = {
  email: string;
  password: string;
};

export type AuthFieldErrors = Partial<Record<"name" | "email" | "password" | "form", string>>;

export type AuthResult =
  | { ok: true; user: AuthUser }
  | { ok: false; errors: AuthFieldErrors; code?: string };

export type AuthClient = {
  signIn: (input: SignInInput) => Promise<AuthResult>;
  signUp: (input: SignUpInput) => Promise<AuthResult>;
  getSession: () => Promise<AuthUser | null>;
  signOut: () => Promise<void>;
  signInWithGoogle: () => Promise<{ ok: true } | { ok: false; code: string; message: string }>;
};

export const AUTH_LIMITS = { name: 120, email: 320, passwordMin: 8, passwordMax: 72 } as const;
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

export function validateSignIn(input: SignInInput): AuthFieldErrors {
  const errors: AuthFieldErrors = {};
  const email = (input.email ?? "").trim();
  const password = input.password ?? "";

  if (!email) errors.email = "Email is required.";
  else if (!EMAIL_RE.test(email)) errors.email = "Enter a valid email address.";

  if (!password) errors.password = "Password is required.";
  return errors;
}

export function validateSignUp(input: SignUpInput): AuthFieldErrors {
  const errors: AuthFieldErrors = {};
  const name = (input.name ?? "").trim();
  const email = (input.email ?? "").trim();
  const password = input.password ?? "";

  if (!name) errors.name = "Name is required.";
  else if (name.length > AUTH_LIMITS.name) errors.name = `Name must be at most ${AUTH_LIMITS.name} characters.`;

  if (!email) errors.email = "Email is required.";
  else if (!EMAIL_RE.test(email)) errors.email = "Enter a valid email address.";

  if (!password) errors.password = "Password is required.";
  else if (password.length < AUTH_LIMITS.passwordMin) {
    errors.password = `Password must be at least ${AUTH_LIMITS.passwordMin} characters.`;
  }

  return errors;
}

export function hasErrors(errors: AuthFieldErrors): boolean {
  return Object.keys(errors).length > 0;
}
