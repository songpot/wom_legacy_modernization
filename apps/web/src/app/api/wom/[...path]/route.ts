import { NextRequest } from "next/server";

/**
 * Server-side BFF proxy for the WOM API.
 *
 * The browser only talks to this same-origin route; the upstream base URL and the
 * development API key stay on the server. Once a real identity provider exists,
 * this is the single place where the bearer token is attached.
 */
// Outside the local development profile both values must be configured. The
// loopback fallbacks exist only so `npm run dev` works without any setup.
const IS_PRODUCTION = process.env.NODE_ENV === "production";
const BASE_URL = process.env.WOM_API_BASE_URL ?? (IS_PRODUCTION ? undefined : "http://127.0.0.1:8080");
const DEV_KEY = process.env.WOM_API_KEY ?? (IS_PRODUCTION ? undefined : "wom-local-dev-key");

async function forward(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
): Promise<Response> {
  if (!BASE_URL || !DEV_KEY) {
    return Response.json(
      {
        code: "CONFIGURATION_ERROR",
        message: "WOM_API_BASE_URL and WOM_API_KEY must be set before the BFF can proxy requests.",
      },
      { status: 503 },
    );
  }

  const { path } = await context.params;
  const target = new URL(`${BASE_URL}/api/ui/v1/${path.map(encodeURIComponent).join("/")}`);
  request.nextUrl.searchParams.forEach((value, key) => {
    target.searchParams.append(key, value);
  });

  const method = request.method;
  const body = method === "GET" || method === "HEAD" ? undefined : await request.text();

  let upstream: Response;
  try {
    upstream = await fetch(target, {
      method,
      headers: {
        "X-WOM-Dev-Key": DEV_KEY,
        ...(body ? { "content-type": "application/json" } : {}),
      },
      body,
      cache: "no-store",
    });
  } catch {
    return Response.json(
      {
        code: "UPSTREAM_UNAVAILABLE",
        message: `WOM API is not reachable at ${BASE_URL}. Start the backend with the local profile.`,
      },
      { status: 502 },
    );
  }

  const text = await upstream.text();
  const contentType = upstream.headers.get("content-type") ?? "application/json";
  return new Response(text.length > 0 ? text : null, {
    status: upstream.status,
    headers: { "content-type": contentType },
  });
}

export const GET = forward;
export const POST = forward;
export const PUT = forward;
export const DELETE = forward;
