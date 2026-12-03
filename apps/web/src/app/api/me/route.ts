import { callBackend, problem, sessionToken } from "@/lib/backend";

export async function GET() {
  const token = await sessionToken();
  if (!token) {
    return problem(401, "unauthorized", "Authentication is required");
  }
  const upstream = await callBackend("/api/v1/auth/me", { method: "GET" }, token);
  return new Response(await upstream.text(), {
    status: upstream.status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}
