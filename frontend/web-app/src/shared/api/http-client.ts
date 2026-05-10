type UnauthorizedHandler = () => void;

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8095";

let accessToken: string | null = null;
let unauthorizedHandler: UnauthorizedHandler | null = null;

export function getApiBaseUrl() {
  return apiBaseUrl;
}

export function setAccessToken(token: string | null) {
  accessToken = token;
}

export function setUnauthorizedHandler(handler: UnauthorizedHandler | null) {
  unauthorizedHandler = handler;
}

export async function apiFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers ?? {});

  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }

  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...init,
    headers,
  });

  if (response.status === 401) {
    accessToken = null;
    unauthorizedHandler?.();
    throw new Error("Your session expired. Please log in again.");
  }

  return response;
}

/**
 * Reads JSON responses and upgrades backend/BFF failures into clearer product-facing messages.
 */
export async function readJson<T>(response: Response, fallbackMessage: string): Promise<T> {
  if (response.ok) {
    return response.json() as Promise<T>;
  }

  throw new Error(await extractApiErrorMessage(response, fallbackMessage));
}

async function extractApiErrorMessage(response: Response, fallbackMessage: string): Promise<string> {
  const contentType = response.headers.get("content-type") ?? "";

  if (contentType.includes("application/json")) {
    const payload = (await response.json()) as {
      error?: string;
      message?: string;
      fieldErrors?: Array<{ field: string; message: string }>;
    };

    if (payload.fieldErrors && payload.fieldErrors.length > 0) {
      return payload.fieldErrors.map((fieldError) => `${fieldError.field}: ${fieldError.message}`).join(" | ");
    }

    return payload.message ?? payload.error ?? fallbackMessage;
  }

  const text = await response.text();
  return text || fallbackMessage;
}
