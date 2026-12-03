import { cookies } from "next/headers";
import { callBackend, SESSION_COOKIE, sessionToken } from "@/lib/backend";

export async function POST() {
  const token = await sessionToken();
  if (token) {
    await callBackend("/api/v1/auth/logout", { method: "POST" }, token);
  }
  const store = await cookies();
  store.delete(SESSION_COOKIE);
  return new Response(null, { status: 204 });
}
