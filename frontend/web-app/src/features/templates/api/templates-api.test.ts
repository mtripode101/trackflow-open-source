import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchActiveTemplates, fetchTemplateDetail } from "./templates-api";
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
            lifecycleStatus: "active",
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
    expect(templates[0].lifecycleStatus).toBe("active");
  });

  test("loads one template detail from the BFF detail endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          templateId: "job-search",
          name: "Job Search",
          description: "Track job applications through statuses, notes, and timeline events.",
          lifecycleStatus: "active",
          fields: [
            {
              key: "company",
              label: "Company",
              type: "text",
              required: true,
              options: [],
            },
          ],
          statuses: [
            {
              value: "saved",
              label: "Saved",
            },
          ],
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const template = await fetchTemplateDetail("job-search");

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/templates/job-search",
      expect.objectContaining({
        headers: expect.any(Headers),
      }),
    );
    expect(template.lifecycleStatus).toBe("active");
    expect(template.fields[0].key).toBe("company");
  });

  test("loads select options from template detail", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          templateId: "travel-planner",
          name: "Travel Planner",
          description: "Plan trips.",
          lifecycleStatus: "active",
          fields: [
            {
              key: "phase",
              label: "Phase",
              type: "select",
              required: true,
              options: [
                { value: "planning", label: "Planning" },
                { value: "booked", label: "Booked" },
              ],
            },
          ],
          statuses: [{ value: "planning", label: "Planning" }],
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const template = await fetchTemplateDetail("travel-planner");

    expect(template.fields[0].options).toEqual([
      { value: "planning", label: "Planning" },
      { value: "booked", label: "Booked" },
    ]);
  });
});
