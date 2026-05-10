import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { apiFetch, setAccessToken, setUnauthorizedHandler } from "./http-client";

describe("http-client", () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    vi.stubGlobal("fetch", fetchMock);
    setAccessToken(null);
    setUnauthorizedHandler(null);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.clearAllMocks();
    setAccessToken(null);
    setUnauthorizedHandler(null);
  });

  test("uses bearer token when one exists", async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify([]), { status: 200 }));
    setAccessToken("token-123");

    await apiFetch("/api/v1/job-search/applications");

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/job-search/applications",
      expect.objectContaining({
        headers: expect.any(Headers),
      }),
    );

    const headers = fetchMock.mock.calls[0][1].headers as Headers;
    expect(headers.get("Authorization")).toBe("Bearer token-123");
  });

  test("handles 401 by invoking the unauthorized callback", async () => {
    const unauthorizedHandler = vi.fn();
    fetchMock.mockResolvedValue(new Response(null, { status: 401 }));
    setAccessToken("token-123");
    setUnauthorizedHandler(unauthorizedHandler);

    await expect(apiFetch("/api/v1/job-search/applications")).rejects.toThrow(
      "Your session expired. Please log in again.",
    );

    expect(unauthorizedHandler).toHaveBeenCalledTimes(1);
  });
});
