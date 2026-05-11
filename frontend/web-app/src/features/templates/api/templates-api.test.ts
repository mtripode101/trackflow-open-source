import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchActiveTemplates } from "./templates-api";
import { setAccessToken, setUnauthorizedHandler } from "../../../shared/api/http-client";

describe("templates-api", () => {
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

  test("loads active templates from the BFF catalog endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify([
          {
            templateId: "job-search",
            templateVersion: 1,
            name: "Job Search",
            description: "Track job applications through statuses, notes, and timeline events.",
          },
        ]),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const templates = await fetchActiveTemplates();

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/templates",
      expect.objectContaining({
        headers: expect.any(Headers),
      }),
    );
    expect(templates[0].templateId).toBe("job-search");
  });
});
