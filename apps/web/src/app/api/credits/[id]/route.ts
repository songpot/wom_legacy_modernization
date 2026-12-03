import { callBackend, isSameOrigin, problem, sessionToken } from "@/lib/backend";

type Context = { params: Promise<{ id: string }> };

export async function GET(_request: Request, context: Context) {
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const { id } = await context.params;
  const upstream = await callBackend(`/api/v1/credit-records/${encodeURIComponent(id)}`, { method: "GET" }, token);
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}

export async function PUT(request: Request, context: Context) {
  if (!isSameOrigin(request)) {
    return problem(403, "forbidden", "Cross-origin request is not allowed");
  }
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const { id } = await context.params;
  const body = await request.text();
  const ifMatch = request.headers.get("If-Match");
  const upstream = await callBackend(
    `/api/v1/credit-records/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body,
      headers: ifMatch ? { "If-Match": ifMatch } : undefined,
    },
    token,
  );
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}
