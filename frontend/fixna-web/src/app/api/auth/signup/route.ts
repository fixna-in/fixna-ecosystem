import { NextResponse } from "next/server";
import { validateSignUp } from "@/lib/auth-contract";
import { registeredUsers } from "../login/route";

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const errors = validateSignUp(body);

    if (Object.keys(errors).length > 0) {
      return NextResponse.json({ ok: false, code: "VALIDATION_FAILED", errors }, { status: 400 });
    }

    const name = (body.name as string).trim();
    const email = (body.email as string).trim().toLowerCase();
    const password = body.password as string;

    if (registeredUsers.has(email)) {
      return NextResponse.json(
        {
          ok: false,
          code: "EMAIL_ALREADY_REGISTERED",
          errors: { email: "This email is already registered. Please sign in." },
        },
        { status: 409 }
      );
    }

    const newUser = {
      id: `fixna-${Math.random().toString(36).slice(2, 8)}`,
      name,
      email,
      passwordHash: password,
      createdAt: new Date().toISOString(),
    };

    registeredUsers.set(email, newUser);

    return NextResponse.json(
      {
        ok: true,
        user: {
          id: newUser.id,
          name: newUser.name,
          email: newUser.email,
          createdAt: newUser.createdAt,
        },
        token: `fixna-jwt-${newUser.id}-${Date.now()}`,
      },
      { status: 201 }
    );
  } catch {
    return NextResponse.json(
      { ok: false, code: "INVALID_JSON", message: "Request body must be valid JSON." },
      { status: 400 }
    );
  }
}
