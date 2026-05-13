import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import {
  createTemplateDraft,
  fetchTemplateDraft,
  publishTemplateDraft,
  updateTemplateDraft,
  validateTemplateDraft,
} from "./templates-admin-api";
import { setAccessToken, setUnauthorizedHandler } from "../../../shared/api/http-client";

describe("templates-admin-api", () => {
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

  test("creates a template draft through the admin endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          templateId: "reading-list",
          templateVersion: 1,
          lifecycleStatus: "draft",
          name: "Reading List",
          description: "Track books to read.",
          recordType: "reading",
          initialStatus: "",
          fields: [],
          statuses: [],
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      ),
    );

    const draft = await createTemplateDraft({
      templateId: "reading-list",
      name: "Reading List",
      description: "Track books to read.",
      recordType: "reading",
      initialStatus: "",
      fields: [],
      statuses: [],
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/template-admin/templates/drafts",
      expect.objectContaining({ method: "POST" }),
    );
    expect(draft.lifecycleStatus).toBe("draft");
  });

  test("loads and updates a draft template through the admin endpoints", async () => {
    fetchMock
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            templateId: "reading-list",
            templateVersion: 1,
            lifecycleStatus: "draft",
            name: "Reading List",
            description: "Track books to read.",
            recordType: "reading",
            initialStatus: "",
            fields: [],
            statuses: [],
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            templateId: "reading-list",
            templateVersion: 1,
            lifecycleStatus: "draft",
            name: "Reading List Updated",
            description: "Track books to read.",
            recordType: "reading",
            initialStatus: "planned",
            fields: [],
            statuses: [],
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        ),
      );

    const draft = await fetchTemplateDraft("reading-list");
    const updatedDraft = await updateTemplateDraft("reading-list", {
      templateId: "reading-list",
      name: "Reading List Updated",
      description: "Track books to read.",
      recordType: "reading",
      initialStatus: "planned",
      fields: [],
      statuses: [],
    });

    expect(draft.templateId).toBe("reading-list");
    expect(updatedDraft.name).toBe("Reading List Updated");
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      "http://localhost:8095/api/v1/template-admin/templates/reading-list/draft",
      expect.objectContaining({ method: "PUT" }),
    );
  });

  test("returns structured validation and publish payloads", async () => {
    fetchMock
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            valid: false,
            errors: [{ code: "missing_fields", field: "fields", message: "At least one field is required." }],
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            published: false,
            validation: {
              valid: false,
              errors: [{ code: "missing_statuses", field: "statuses", message: "At least one status is required." }],
            },
            template: null,
          }),
          { status: 400, headers: { "Content-Type": "application/json" } },
        ),
      );

    const validation = await validateTemplateDraft("reading-list");
    const publication = await publishTemplateDraft("reading-list");

    expect(validation.valid).toBe(false);
    expect(publication.published).toBe(false);
    expect(publication.validation.errors[0].code).toBe("missing_statuses");
  });
});
