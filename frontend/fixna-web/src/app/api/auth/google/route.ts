import { NextResponse } from "next/server";

export async function GET(request: Request) {
  const clientId = process.env.GOOGLE_CLIENT_ID;
  if (!clientId) {
    return NextResponse.json(
      {
        ok: false,
        code: "OAUTH_NOT_CONFIGURED",
        message: "Google OAuth is not configured on this environment. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET.",
      },
      { status: 501 }
    );
  }
  return NextResponse.redirect(new URL("/?auth=success", request.url));
}
