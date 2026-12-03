import { callBackend, problem, sessionToken } from "@/lib/backend";

type Context = { params: Promise<{ id: string }> };

export async function GET(_request: Request, context: Context) {
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const { id } = await context.params;
  const upstream = await callBackend(
    `/api/v1/credit-records/${encodeURIComponent(id)}/audit`,
    { method: "GET" },
    token,
  );
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}
