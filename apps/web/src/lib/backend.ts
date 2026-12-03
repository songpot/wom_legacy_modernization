import { cookies } from "next/headers";

export const SESSION_COOKIE = "wom_session";

const API_BASE_URL = process.env.API_BASE_URL ?? "http://127.0.0.1:8080";

export async function sessionToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(SESSION_COOKIE)?.value ?? null;
}

export async function callBackend(
  path: string,
  init: RequestInit,
  token: string | null,
): Promise<Response> {
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");
  if (init.body) {
    headers.set("Content-Type", "application/json");
  }
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  const incomingCorrelation = init.headers instanceof Headers
    ? init.headers.get("X-Correlation-Id")
    : null;
  if (incomingCorrelation) {
    headers.set("X-Correlation-Id", incomingCorrelation);
  }

  try {
    return await fetch(`${API_BASE_URL}${path}`, {
      ...init,
      headers,
      cache: "no-store",
    });
  } catch {
    return Response.json(
      {
        code: "backend_unavailable",
        detail: "The POC API is not reachable. Check that the api service is running.",
      },
      { status: 502 },
    );
  }
}

export function problem(status: number, code: string, detail: string): Response {
  return Response.json({ code, detail }, { status });
}

/** Same-origin check for state-changing BFF routes (CSRF defence in depth). */
export function isSameOrigin(request: Request): boolean {
  const origin = request.headers.get("origin");
  if (!origin) {
    return true;
  }
  try {
    const originHost = new URL(origin).host;
    // Behind the Next.js server the request URL can be normalised to the
    // container's internal host (localhost:3000). The forwarded Host header is
    // what the browser actually used, so prefer it.
    const forwardedHost = request.headers.get("x-forwarded-host");
    const hostHeader = forwardedHost ?? request.headers.get("host");
    if (hostHeader) {
      return originHost === hostHeader.split(",")[0].trim();
    }
    return originHost === new URL(request.url).host;
  } catch {
    return false;
  }
}
