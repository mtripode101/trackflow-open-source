import { apiFetch, readJson } from "../../../shared/api/http-client";
import type { AuthTokenResponse, AuthUser, LoginInput, RegisterInput } from "../types/auth";

export async function registerUser(input: RegisterInput): Promise<AuthTokenResponse> {
  const response = await apiFetch("/api/v1/auth/register", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(input),
  });

  return readJson<AuthTokenResponse>(response, "Could not register the user.");
}

export async function loginUser(input: LoginInput): Promise<AuthTokenResponse> {
  const response = await apiFetch("/api/v1/auth/login", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(input),
  });

  return readJson<AuthTokenResponse>(response, "Could not log in.");
}

export async function fetchCurrentUser(): Promise<AuthUser> {
  const response = await apiFetch("/api/v1/auth/me");
  return readJson<AuthUser>(response, "Could not restore the current session.");
}
