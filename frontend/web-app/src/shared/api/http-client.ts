type UnauthorizedHandler = () => void;

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly code?: string,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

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

  const payload = await extractApiError(response, fallbackMessage);
  throw new ApiError(payload.message, response.status, payload.code);
}

export function isApiErrorWithStatus(error: unknown, status: number) {
  return error instanceof ApiError && error.status === status;
}

async function extractApiError(
  response: Response,
  fallbackMessage: string,
): Promise<{ message: string; code?: string }> {
  const contentType = response.headers.get("content-type") ?? "";

  if (contentType.includes("application/json")) {
    const payload = (await response.json()) as {
      code?: string;
      error?: string;
      message?: string;
      fieldErrors?: Array<{ field: string; message: string }>;
    };

    if (payload.fieldErrors && payload.fieldErrors.length > 0) {
      return {
        code: payload.code ?? payload.error,
        message: payload.fieldErrors.map((fieldError) => `${fieldError.field}: ${fieldError.message}`).join(" | "),
      };
    }

    return {
      code: payload.code ?? payload.error,
      message: payload.message ?? payload.error ?? fallbackMessage,
    };
  }

  const text = await response.text();
  return { message: text || fallbackMessage };
}
