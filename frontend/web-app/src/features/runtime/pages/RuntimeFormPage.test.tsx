import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { ApiError } from "../../../shared/api/http-client";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { createRuntimeRecord } from "../api/runtime-api";
import { RuntimeFormPage } from "./RuntimeFormPage";

vi.mock("../../templates/api/templates-api", () => ({
  fetchTemplateDetail: vi.fn(),
}));

vi.mock("../api/runtime-api", () => ({
  createRuntimeRecord: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);
const createRuntimeRecordMock = vi.mocked(createRuntimeRecord);

function renderRuntimeFormPage(initialEntry = "/app/runtime/templates/travel-planner/create") {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
    },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/app/runtime/templates/:templateId/create" element={<RuntimeFormPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("RuntimeFormPage", () => {
  beforeEach(() => {
    fetchTemplateDetailMock.mockReset();
    createRuntimeRecordMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("loads active template metadata and renders dynamic fields", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByText("Travel Planner")).toBeInTheDocument());

    expect(screen.getByLabelText("Destination *")).toHaveAttribute("type", "text");
    expect(screen.getByLabelText("Notes")).toBeInstanceOf(HTMLTextAreaElement);
    expect(screen.getByLabelText("Booking URL")).toHaveAttribute("type", "url");
    expect(screen.getByLabelText("Start Date")).toHaveAttribute("type", "date");
    expect(screen.getByLabelText("Budget")).toHaveAttribute("type", "number");
    expect(screen.getByLabelText("Travel Mode")).toBeInstanceOf(HTMLSelectElement);
    expect(screen.getByRole("option", { name: "Flight" })).toBeInTheDocument();
  });

  test("shows client-side required field feedback before submit", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByText("Travel Planner")).toBeInTheDocument());
    fireEvent.submit(screen.getByRole("button", { name: "Create record" }).closest("form")!);

    expect(await screen.findByText("Destination is required.")).toBeInTheDocument();
    expect(createRuntimeRecordMock).not.toHaveBeenCalled();
  });

  test("submits runtime values and renders success result", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    createRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-123",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T10:15:30Z",
      fieldValues: {
        destination: "Buenos Aires",
      },
    });

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByLabelText("Destination *")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Destination *"), {
      target: { value: "Buenos Aires" },
    });
    fireEvent.change(screen.getByLabelText("Travel Mode"), {
      target: { value: "flight" },
    });
    fireEvent.submit(screen.getByRole("button", { name: "Create record" }).closest("form")!);

    await waitFor(() => expect(createRuntimeRecordMock).toHaveBeenCalled());
    expect(createRuntimeRecordMock.mock.calls[0][0]).toEqual({
      templateId: "travel-planner",
      fieldValues: {
        destination: "Buenos Aires",
        travelMode: "flight",
      },
    });
    expect(await screen.findByText("Runtime record created.")).toBeInTheDocument();
    expect(screen.getByText("REC-123")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "View runtime records" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner",
    );
  });

  test("shows backend validation field errors next to inputs", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    createRuntimeRecordMock.mockRejectedValue(
      new ApiError("Runtime record is missing required fields.", 400, "runtime_required_field_missing", [
        { field: "destination", message: "Destination is required." },
      ]),
    );

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByLabelText("Destination *")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Destination *"), {
      target: { value: "Buenos Aires" },
    });
    fireEvent.submit(screen.getByRole("button", { name: "Create record" }).closest("form")!);

    expect(await screen.findByText("Destination is required.")).toBeInTheDocument();
    expect(screen.queryByText("Runtime record is missing required fields.")).not.toBeInTheDocument();
  });

  test("shows invalid select errors next to the select field", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    createRuntimeRecordMock.mockRejectedValue(
      new ApiError("Runtime record validation failed.", 400, "invalid_select_option", [
        { field: "travelMode", message: "Selected value is not allowed." },
      ]),
    );

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByLabelText("Travel Mode")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Destination *"), {
      target: { value: "Buenos Aires" },
    });
    fireEvent.change(screen.getByLabelText("Travel Mode"), {
      target: { value: "flight" },
    });
    fireEvent.submit(screen.getByRole("button", { name: "Create record" }).closest("form")!);

    expect(await screen.findByText("Selected value is not allowed.")).toBeInTheDocument();
  });

  test("select without options stays disabled and shows safe helper text", async () => {
    fetchTemplateDetailMock.mockResolvedValue({
      ...activeTemplate(),
      fields: activeTemplate().fields.map((field) =>
        field.key === "travelMode" ? { ...field, options: [] } : field,
      ),
    });

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByLabelText("Travel Mode")).toBeInTheDocument());
    expect(screen.getByLabelText("Travel Mode")).toBeDisabled();
    expect(
      screen.getByText("Select fields need option metadata before they can be submitted from this runtime UI."),
    ).toBeInTheDocument();
  });

  test("keeps backend general validation errors visible", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    createRuntimeRecordMock.mockRejectedValue(
      new ApiError("Runtime record request failed validation.", 400, "validation_error"),
    );

    renderRuntimeFormPage();

    await waitFor(() => expect(screen.getByLabelText("Destination *")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Destination *"), {
      target: { value: "Buenos Aires" },
    });
    fireEvent.submit(screen.getByRole("button", { name: "Create record" }).closest("form")!);

    expect(await screen.findByText("Runtime record request failed validation.")).toBeInTheDocument();
  });

  test("renders unavailable state when template is missing", async () => {
    fetchTemplateDetailMock.mockRejectedValue(new Error("Template not found."));

    renderRuntimeFormPage();

    expect(await screen.findByText("Runtime form unavailable.")).toBeInTheDocument();
    expect(screen.getByText("Template not found.")).toBeInTheDocument();
  });

  test("renders unavailable state for draft and archived templates", async () => {
    fetchTemplateDetailMock.mockResolvedValue({
      ...activeTemplate(),
      lifecycleStatus: "draft",
    });

    const { rerender } = renderRuntimeFormPage();

    expect(await screen.findByText("Only active templates can create runtime records.")).toBeInTheDocument();

    const queryClient = new QueryClient({
      defaultOptions: {
        queries: {
          retry: false,
        },
      },
    });
    fetchTemplateDetailMock.mockResolvedValue({
      ...activeTemplate(),
      lifecycleStatus: "archived",
    });

    rerender(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter initialEntries={["/app/runtime/templates/travel-planner/create"]}>
          <Routes>
            <Route path="/app/runtime/templates/:templateId/create" element={<RuntimeFormPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText("Only active templates can create runtime records.")).toBeInTheDocument();
  });
});

function activeTemplate() {
  return {
    templateId: "travel-planner",
    name: "Travel Planner",
    description: "Plan trips.",
    lifecycleStatus: "active" as const,
    fields: [
      { key: "destination", label: "Destination", type: "text", required: true },
      { key: "notes", label: "Notes", type: "textarea", required: false },
      { key: "bookingUrl", label: "Booking URL", type: "url", required: false },
      { key: "startDate", label: "Start Date", type: "date", required: false },
      { key: "budget", label: "Budget", type: "number", required: false },
      {
        key: "travelMode",
        label: "Travel Mode",
        type: "select",
        required: false,
        options: [
          { value: "flight", label: "Flight" },
          { value: "train", label: "Train" },
        ],
      },
    ],
    statuses: [{ value: "planning", label: "Planning" }],
  };
}
