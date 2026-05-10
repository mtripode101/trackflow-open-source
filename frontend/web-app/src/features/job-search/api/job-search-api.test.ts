import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchApplications } from "./job-search-api";
import { setAccessToken, setUnauthorizedHandler } from "../../../shared/api/http-client";

describe("job-search-api", () => {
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

  test("sends authorization header when token exists", async () => {
    fetchMock.mockResolvedValue(
      new Response("[]", {
        status: 200,
        headers: {
          "Content-Type": "application/json",
        },
      }),
    );
    setAccessToken("token-123");

    await fetchApplications();

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe("http://localhost:8095/api/v1/job-search/applications");
    const headers = init.headers as Headers;
    expect(headers.get("Authorization")).toBe("Bearer token-123");
  });
});
