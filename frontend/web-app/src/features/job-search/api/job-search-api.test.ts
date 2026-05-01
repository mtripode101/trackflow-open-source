import { afterEach, describe, expect, it, vi } from "vitest";
import { fetchJobSearchTemplate } from "./job-search-api";

describe("job-search-api", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("fetches the seeded Job Search template metadata from the BFF", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          templateId: "job-search",
          name: "Job Search",
          description: "Track job applications through statuses, notes, and timeline events.",
          fields: [{ key: "company", label: "Company", type: "text", required: true }],
          statuses: [{ value: "saved", label: "Saved" }],
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      ),
    );
    vi.stubGlobal("fetch", fetchMock);

    const template = await fetchJobSearchTemplate();

    expect(fetchMock).toHaveBeenCalledWith("http://localhost:8095/api/v1/job-search/template");
    expect(template.templateId).toBe("job-search");
    expect(template.statuses[0].value).toBe("saved");
  });
});
