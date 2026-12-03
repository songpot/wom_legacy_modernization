export class ApiError extends Error {
  status: number;
  code: string;
  correlationId?: string;

  constructor(status: number, message: string, code = "error", correlationId?: string) {
    super(message);
    this.status = status;
    this.code = code;
    this.correlationId = correlationId;
  }
}

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      Accept: "application/json",
      ...(init?.body ? { "Content-Type": "application/json" } : {}),
      ...(init?.headers ?? {}),
    },
    cache: "no-store",
  });

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  const body = text ? JSON.parse(text) : null;

  if (!response.ok) {
    throw new ApiError(
      response.status,
      body?.detail ?? body?.message ?? `Request failed (${response.status})`,
      body?.code ?? "error",
      body?.correlationId,
    );
  }
  return body as T;
}
