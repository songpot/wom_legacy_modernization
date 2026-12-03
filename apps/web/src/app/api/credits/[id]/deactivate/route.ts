import { callBackend, isSameOrigin, problem, sessionToken } from "@/lib/backend";

type Context = { params: Promise<{ id: string }> };

export async function POST(request: Request, context: Context) {
  if (!isSameOrigin(request)) {
    return problem(403, "forbidden", "Cross-origin request is not allowed");
  }
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const { id } = await context.params;
  const upstream = await callBackend(
    `/api/v1/credit-records/${encodeURIComponent(id)}/deactivate`,
    { method: "POST" },
    token,
  );
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}
