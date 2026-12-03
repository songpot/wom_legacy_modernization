import { callBackend, isSameOrigin, problem, sessionToken } from "@/lib/backend";

export async function GET(request: Request) {
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const query = new URL(request.url).search;
  const upstream = await callBackend(`/api/v1/credit-records${query}`, { method: "GET" }, token);
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}

export async function POST(request: Request) {
  if (!isSameOrigin(request)) {
    return problem(403, "forbidden", "Cross-origin request is not allowed");
  }
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const body = await request.text();
  const upstream = await callBackend(
    "/api/v1/credit-records",
    {
      method: "POST",
      body,
      headers: { "X-Correlation-Id": request.headers.get("X-Correlation-Id") ?? "" },
    },
    token,
  );
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}
