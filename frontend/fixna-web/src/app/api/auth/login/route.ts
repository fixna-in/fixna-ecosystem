import { NextResponse } from "next/server";
import { validateSignIn } from "@/lib/auth-contract";

export const registeredUsers = new Map<string, { id: string; name: string; email: string; passwordHash: string; createdAt: string }>();

registeredUsers.set("demo@fixna.io", {
  id: "fixna-001",
  name: "Demo User",
  email: "demo@fixna.io",
  passwordHash: "password123",
  createdAt: "2026-01-15T09:00:00Z",
});

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const errors = validateSignIn(body);

    if (Object.keys(errors).length > 0) {
      return NextResponse.json({ ok: false, code: "VALIDATION_FAILED", errors }, { status: 400 });
    }

    const email = (body.email as string).trim().toLowerCase();
    const password = body.password as string;

    const user = registeredUsers.get(email);
    if (!user || user.passwordHash !== password) {
      return NextResponse.json(
        {
          ok: false,
          code: "INVALID_CREDENTIALS",
          errors: { email: "Invalid email or password.", password: "Invalid email or password." },
        },
        { status: 401 }
      );
    }

    return NextResponse.json({
      ok: true,
      user: {
        id: user.id,
        name: user.name,
        email: user.email,
        createdAt: user.createdAt,
      },
      token: `fixna-jwt-${user.id}-${Date.now()}`,
    });
  } catch {
    return NextResponse.json(
      { ok: false, code: "INVALID_JSON", message: "Request body must be valid JSON." },
      { status: 400 }
    );
  }
}
