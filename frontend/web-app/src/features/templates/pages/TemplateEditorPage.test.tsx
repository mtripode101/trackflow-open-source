import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { ApiError } from "../../../shared/api/http-client";
import { TemplateEditorPage } from "./TemplateEditorPage";
import { fetchTemplateDetail } from "../api/templates-api";
import {
  createTemplateDraft,
  fetchTemplateDraft,
  publishTemplateDraft,
  updateTemplateDraft,
  validateTemplateDraft,
} from "../api/templates-admin-api";

vi.mock("../api/templates-api", () => ({
  fetchActiveTemplates: vi.fn(),
  fetchTemplateDetail: vi.fn(),
}));

vi.mock("../api/templates-admin-api", () => ({
  createTemplateDraft: vi.fn(),
  fetchTemplateDraft: vi.fn(),
  updateTemplateDraft: vi.fn(),
  validateTemplateDraft: vi.fn(),
  publishTemplateDraft: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);
const createTemplateDraftMock = vi.mocked(createTemplateDraft);
const fetchTemplateDraftMock = vi.mocked(fetchTemplateDraft);
const updateTemplateDraftMock = vi.mocked(updateTemplateDraft);
const validateTemplateDraftMock = vi.mocked(validateTemplateDraft);
const publishTemplateDraftMock = vi.mocked(publishTemplateDraft);

function renderEditor(initialEntry: string) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
      mutations: {
        retry: false,
      },
    },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/app/templates/new" element={<TemplateEditorPage />} />
          <Route path="/app/templates/:templateId/edit" element={<TemplateEditorPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

const draftTemplate = {
  templateId: "reading-list",
  templateVersion: 1,
  lifecycleStatus: "draft" as const,
  name: "Reading List",
  description: "Track books to read.",
  recordType: "reading",
  initialStatus: "planned",
  fields: [{ fieldKey: "title", label: "Title", fieldType: "text", required: true, displayOrder: 1 }],
  statuses: [{ statusValue: "planned", label: "Planned", displayOrder: 1 }],
};

describe("TemplateEditorPage", () => {
  beforeEach(() => {
    fetchTemplateDetailMock.mockReset();
    createTemplateDraftMock.mockReset();
    fetchTemplateDraftMock.mockReset();
    updateTemplateDraftMock.mockReset();
    validateTemplateDraftMock.mockReset();
    publishTemplateDraftMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("create draft form renders", () => {
    renderEditor("/app/templates/new");

    expect(screen.getByRole("heading", { name: "New Draft Template" })).toBeInTheDocument();
    expect(screen.getByLabelText("Template ID")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Create draft" })).toBeInTheDocument();
  });

  test("draft edit form renders and add remove field/status works", async () => {
    const user = userEvent.setup();
    fetchTemplateDraftMock.mockResolvedValue(draftTemplate);

    renderEditor("/app/templates/reading-list/edit");

    await waitFor(() => expect(screen.getByDisplayValue("Reading List")).toBeInTheDocument());
    expect(screen.getByText("Draft")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Add field" }));
    expect(screen.getAllByText("Remove field")).toHaveLength(2);
    await user.click(screen.getAllByText("Remove field")[1]);
    expect(screen.getAllByText("Remove field")).toHaveLength(1);

    await user.click(screen.getByRole("button", { name: "Add status" }));
    expect(screen.getAllByText("Remove status")).toHaveLength(2);
    await user.click(screen.getAllByText("Remove status")[1]);
    expect(screen.getAllByText("Remove status")).toHaveLength(1);
  });

  test("validate draft errors render", async () => {
    const user = userEvent.setup();
    fetchTemplateDraftMock.mockResolvedValue(draftTemplate);
    validateTemplateDraftMock.mockResolvedValue({
      valid: false,
      errors: [{ code: "missing_fields", field: "fields", message: "At least one field is required." }],
    });

    renderEditor("/app/templates/reading-list/edit");

    await waitFor(() => expect(screen.getByDisplayValue("Reading List")).toBeInTheDocument());
    await user.click(screen.getByRole("button", { name: "Validate draft" }));

    await waitFor(() => expect(screen.getByText("Validation issues")).toBeInTheDocument());
    expect(screen.getByText("fields: At least one field is required.")).toBeInTheDocument();
  });

  test("validate draft success renders independently from save confirmation", async () => {
    const user = userEvent.setup();
    fetchTemplateDraftMock.mockResolvedValue(draftTemplate);
    validateTemplateDraftMock.mockResolvedValue({
      valid: true,
      errors: [],
    });

    renderEditor("/app/templates/reading-list/edit");

    await waitFor(() => expect(screen.getByDisplayValue("Reading List")).toBeInTheDocument());
    await user.click(screen.getByRole("button", { name: "Validate draft" }));

    await waitFor(() => expect(screen.getByText("Draft is ready to publish.")).toBeInTheDocument());
    expect(screen.getByText("Template validation passed.")).toBeInTheDocument();
  });

  test("successful draft save shows visible confirmation", async () => {
    const user = userEvent.setup();
    fetchTemplateDraftMock.mockResolvedValue(draftTemplate);
    updateTemplateDraftMock.mockResolvedValue({
      ...draftTemplate,
      name: "Reading List Updated",
    });

    renderEditor("/app/templates/reading-list/edit");

    await waitFor(() => expect(screen.getByDisplayValue("Reading List")).toBeInTheDocument());
    await user.clear(screen.getByLabelText("Name"));
    await user.type(screen.getByLabelText("Name"), "Reading List Updated");
    await user.click(screen.getByRole("button", { name: "Save draft" }));

    await waitFor(() => expect(screen.getByRole("status")).toHaveTextContent("Draft saved."));
    expect(screen.queryByText("Template validation passed.")).not.toBeInTheDocument();
  });

  test("publish success updates UI to read-only state", async () => {
    const user = userEvent.setup();
    fetchTemplateDraftMock.mockResolvedValue(draftTemplate);
    publishTemplateDraftMock.mockResolvedValue({
      published: true,
      validation: { valid: true, errors: [] },
      template: { ...draftTemplate, lifecycleStatus: "active" as const },
    });

    renderEditor("/app/templates/reading-list/edit");

    await waitFor(() => expect(screen.getByDisplayValue("Reading List")).toBeInTheDocument());
    await user.click(screen.getByRole("button", { name: "Publish draft" }));

    await waitFor(() =>
      expect(screen.getByText("Template published. It is now active and read-only.")).toBeInTheDocument(),
    );
    expect(screen.queryByRole("button", { name: "Save draft" })).not.toBeInTheDocument();
  });

  test("publish failure shows backend validation errors", async () => {
    const user = userEvent.setup();
    fetchTemplateDraftMock.mockResolvedValue(draftTemplate);
    publishTemplateDraftMock.mockResolvedValue({
      published: false,
      validation: {
        valid: false,
        errors: [{ code: "missing_statuses", field: "statuses", message: "At least one status is required." }],
      },
      template: null,
    });

    renderEditor("/app/templates/reading-list/edit");

    await waitFor(() => expect(screen.getByDisplayValue("Reading List")).toBeInTheDocument());
    await user.click(screen.getByRole("button", { name: "Publish draft" }));

    await waitFor(() => expect(screen.getByText("Validation issues")).toBeInTheDocument());
    expect(screen.getByText("statuses: At least one status is required.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Save draft" })).toBeInTheDocument();
  });

  test("active template edit route renders read-only state", async () => {
    fetchTemplateDraftMock.mockRejectedValue(new ApiError("Resource not found.", 404, "not_found"));
    fetchTemplateDetailMock.mockResolvedValue({
      templateId: "job-search",
      name: "Job Search",
      description: "Track job applications through statuses, notes, and timeline events.",
      lifecycleStatus: "active",
      fields: [{ key: "company", label: "Company", type: "text", required: true }],
      statuses: [{ value: "saved", label: "Saved" }],
    });

    renderEditor("/app/templates/job-search/edit");

    await waitFor(() => expect(screen.getByText("This template is not editable from the current lifecycle state.")).toBeInTheDocument());
    expect(screen.queryByRole("button", { name: "Save draft" })).not.toBeInTheDocument();
  });

  test("archived template edit route renders read-only state", async () => {
    fetchTemplateDraftMock.mockRejectedValue(new ApiError("Resource not found.", 404, "not_found"));
    fetchTemplateDetailMock.mockResolvedValue({
      templateId: "old-travel-planner",
      name: "Old Travel Planner",
      description: "Archived planning template.",
      lifecycleStatus: "archived",
      fields: [{ key: "destination", label: "Destination", type: "text", required: true }],
      statuses: [{ value: "planned", label: "Planned" }],
    });

    renderEditor("/app/templates/old-travel-planner/edit");

    await waitFor(() => expect(screen.getByText("Old Travel Planner")).toBeInTheDocument());
    expect(screen.getByText("Archived")).toBeInTheDocument();
    expect(screen.getByText("This template is not editable from the current lifecycle state.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Save draft" })).not.toBeInTheDocument();
  });

  test("missing template edit route renders not-found state", async () => {
    fetchTemplateDraftMock.mockRejectedValue(new ApiError("Resource not found.", 404, "not_found"));
    fetchTemplateDetailMock.mockRejectedValue(new ApiError("Resource not found.", 404, "not_found"));

    renderEditor("/app/templates/missing-template/edit");

    await waitFor(() => expect(screen.getByText("Template editor unavailable.")).toBeInTheDocument());
    expect(screen.getByText("Template not found.")).toBeInTheDocument();
  });
});
