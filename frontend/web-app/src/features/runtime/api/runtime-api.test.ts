import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { setAccessToken, setUnauthorizedHandler } from "../../../shared/api/http-client";
import { createRuntimeRecord } from "./runtime-api";

describe("runtime-api", () => {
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

  test("creates a runtime record through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          publicId: "REC-123",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "planning",
          createdAt: "2026-05-13T10:15:30Z",
          fieldValues: {
            destination: "Buenos Aires",
          },
        }),
        {
          status: 201,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await createRuntimeRecord({
      templateId: "travel-planner",
      fieldValues: {
        destination: "Buenos Aires",
      },
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          fieldValues: {
            destination: "Buenos Aires",
          },
        }),
      }),
    );
    expect(response.publicId).toBe("REC-123");
  });
});
