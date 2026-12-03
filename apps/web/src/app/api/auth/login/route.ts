import { cookies } from "next/headers";
import { callBackend, isSameOrigin, problem, SESSION_COOKIE } from "@/lib/backend";

interface LoginResponse {
  token: string;
  expiresAt: string;
  user: unknown;
}

export async function POST(request: Request) {
  if (!isSameOrigin(request)) {
    return problem(403, "forbidden", "Cross-origin login is not allowed");
  }

  const body = await request.json().catch(() => null);
  if (!body?.username || !body?.password) {
    return problem(400, "invalid_request", "username and password are required");
  }

  const upstream = await callBackend(
    "/api/v1/auth/login",
    { method: "POST", body: JSON.stringify({ username: body.username, password: body.password }) },
    null,
  );
  const payload = (await upstream.json()) as LoginResponse & { detail?: string; code?: string };
  if (!upstream.ok) {
    return Response.json(payload, { status: upstream.status });
  }

  const expiresAt = new Date(`${payload.expiresAt}Z`);
  const maxAge = Math.max(60, Math.floor((expiresAt.getTime() - Date.now()) / 1000));

  const store = await cookies();
  store.set(SESSION_COOKIE, payload.token, {
    httpOnly: true,
    sameSite: "lax",
    secure: process.env.NODE_ENV === "production",
    path: "/",
    maxAge,
  });

  return Response.json({ user: payload.user });
}
