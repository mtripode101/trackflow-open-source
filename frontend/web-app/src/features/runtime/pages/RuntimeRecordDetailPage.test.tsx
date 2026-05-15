import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import {
  addRuntimeNote,
  changeRuntimeRecordStatus,
  fetchRuntimeRecord,
  fetchRuntimeTimeline,
  updateRuntimeRecord,
} from "../api/runtime-api";
import { RuntimeRecordDetailPage } from "./RuntimeRecordDetailPage";
import { ApiError } from "../../../shared/api/http-client";

vi.mock("../../templates/api/templates-api", () => ({
  fetchTemplateDetail: vi.fn(),
}));

vi.mock("../api/runtime-api", () => ({
  addRuntimeNote: vi.fn(),
  changeRuntimeRecordStatus: vi.fn(),
  fetchRuntimeRecord: vi.fn(),
  fetchRuntimeTimeline: vi.fn(),
  updateRuntimeRecord: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);
const addRuntimeNoteMock = vi.mocked(addRuntimeNote);
const changeRuntimeRecordStatusMock = vi.mocked(changeRuntimeRecordStatus);
const fetchRuntimeRecordMock = vi.mocked(fetchRuntimeRecord);
const fetchRuntimeTimelineMock = vi.mocked(fetchRuntimeTimeline);
const updateRuntimeRecordMock = vi.mocked(updateRuntimeRecord);

function renderRuntimeRecordDetailPage(
  initialEntry = "/app/runtime/templates/travel-planner/records/REC-200",
) {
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
          <Route
            path="/app/runtime/templates/:templateId/records/:publicId"
            element={<RuntimeRecordDetailPage />}
          />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("RuntimeRecordDetailPage", () => {
  beforeEach(() => {
    fetchTemplateDetailMock.mockReset();
    addRuntimeNoteMock.mockReset();
    changeRuntimeRecordStatusMock.mockReset();
    fetchRuntimeRecordMock.mockReset();
    fetchRuntimeTimelineMock.mockReset();
    updateRuntimeRecordMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("loads runtime record detail and renders all field values", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        owner: "Martin",
        notes: "Window seat",
        phase: "planning",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByText("REC-200")).toBeInTheDocument());
    expect(screen.getByText("planning")).toBeInTheDocument();
    expect(screen.getByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.getByText("Martin")).toBeInTheDocument();
    expect(screen.getByText("Window seat")).toBeInTheDocument();
    expect(screen.getByText("Planning")).toBeInTheDocument();
    expect(screen.getByLabelText("Target status")).toHaveValue("planning");
    expect(screen.getByRole("button", { name: "Update status" })).toBeDisabled();
    expect(screen.getByRole("link", { name: /Back to runtime records/i })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner",
    );
    expect(screen.getByRole("link", { name: "Create record" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/create",
    );
    expect(await screen.findByText("Record created")).toBeInTheDocument();
    expect(screen.getByText("Status changed")).toBeInTheDocument();
    expect(screen.getByText("Record updated")).toBeInTheDocument();
    expect(screen.getByText("Note added")).toBeInTheDocument();
  });

  test("renders unavailable state when record is missing", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockRejectedValue(new Error("Runtime record not found."));

    renderRuntimeRecordDetailPage();

    expect(await screen.findByText("Runtime record unavailable.")).toBeInTheDocument();
    expect(screen.getByText("Runtime record not found.")).toBeInTheDocument();
  });

  test("keeps a clear loading state while record detail loads", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockReturnValue(new Promise(() => {}));

    renderRuntimeRecordDetailPage();

    expect(await screen.findByText("Loading runtime record...")).toBeInTheDocument();
  });

  test("edits runtime fields and refreshes detail state", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        phase: "planning",
        notes: "Window seat",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());
    updateRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Mendoza",
        phase: "booked",
        notes: "Updated after call.",
      },
    });

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByRole("button", { name: "Edit fields" })).toBeInTheDocument());
    fireEvent.click(screen.getByRole("button", { name: "Edit fields" }));
    expect(screen.getByLabelText(/Destination/)).toHaveValue("Buenos Aires");
    expect(screen.getByLabelText(/Phase/)).toHaveValue("planning");
    expect(screen.getByText("Choose one of the configured template options.")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText(/Destination/), { target: { value: "Mendoza" } });
    fireEvent.change(screen.getByLabelText(/Phase/), { target: { value: "booked" } });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));

    await waitFor(() => expect(updateRuntimeRecordMock).toHaveBeenCalled());
    expect(updateRuntimeRecordMock.mock.calls[0][0]).toEqual({
      templateId: "travel-planner",
      publicId: "REC-200",
      fieldValues: expect.objectContaining({
        destination: "Mendoza",
        phase: "booked",
      }),
    });
    expect(updateRuntimeRecordMock.mock.calls[0][0].fieldValues).not.toHaveProperty("status");
    expect(await screen.findByText("Runtime record updated.")).toBeInTheDocument();
  });

  test("canceling edit restores read-only view", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        phase: "planning",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByRole("button", { name: "Edit fields" })).toBeInTheDocument());
    fireEvent.click(screen.getByRole("button", { name: "Edit fields" }));
    fireEvent.change(screen.getByLabelText(/Destination/), { target: { value: "Mendoza" } });
    fireEvent.click(screen.getByRole("button", { name: "Cancel" }));

    expect(screen.getByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Save changes" })).not.toBeInTheDocument();
  });

  test("renders runtime edit validation errors inline", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        phase: "planning",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());
    updateRuntimeRecordMock.mockRejectedValue(
      new ApiError("Runtime record is missing required fields.", 400, "missing_required_field", [
        { field: "destination", message: "Destination is required." },
      ]),
    );

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByRole("button", { name: "Edit fields" })).toBeInTheDocument());
    fireEvent.click(screen.getByRole("button", { name: "Edit fields" }));
    fireEvent.change(screen.getByLabelText(/Destination/), { target: { value: "" } });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));

    expect(await screen.findByText("Destination is required.")).toBeInTheDocument();
    expect(screen.getByText("Runtime record is missing required fields.")).toBeInTheDocument();
  });

  test("changes status and renders success feedback", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        phase: "planning",
      },
    });
    changeRuntimeRecordStatusMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "booked",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        phase: "planning",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByLabelText("Target status")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Target status"), { target: { value: "booked" } });
    fireEvent.click(screen.getByRole("button", { name: "Update status" }));

    await waitFor(() => expect(changeRuntimeRecordStatusMock).toHaveBeenCalled());
    expect(changeRuntimeRecordStatusMock.mock.calls[0][0]).toEqual({
      templateId: "travel-planner",
      publicId: "REC-200",
      status: "booked",
    });
    expect(await screen.findByText("Status updated to booked.")).toBeInTheDocument();
  });

  test("renders runtime status errors clearly", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());
    changeRuntimeRecordStatusMock.mockRejectedValue(
      new Error("Runtime status is not defined by this template."),
    );

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByLabelText("Target status")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Target status"), { target: { value: "booked" } });
    fireEvent.click(screen.getByRole("button", { name: "Update status" }));

    expect(await screen.findByText("Runtime status is not defined by this template.")).toBeInTheDocument();
  });

  test("adds a runtime note and renders success feedback", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());
    addRuntimeNoteMock.mockResolvedValue({
      type: "runtime_note_added",
      createdAt: "2026-05-13T11:20:00Z",
      actor: "user-001",
      message: "Added note: Flight booked for June.",
      metadata: {
        note: "Flight booked for June.",
      },
    });

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByLabelText("Add note")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Add note"), {
      target: { value: "Flight booked for June." },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add note" }));

    await waitFor(() => expect(addRuntimeNoteMock).toHaveBeenCalled());
    expect(addRuntimeNoteMock.mock.calls[0][0]).toEqual({
      templateId: "travel-planner",
      publicId: "REC-200",
      note: "Flight booked for June.",
    });
    expect(await screen.findByText("Note added.")).toBeInTheDocument();
  });

  test("renders runtime note validation errors clearly", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-200",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
      },
    });
    fetchRuntimeTimelineMock.mockResolvedValue(runtimeTimeline());
    addRuntimeNoteMock.mockRejectedValue(new Error("Runtime note is required."));

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByLabelText("Add note")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Add note"), {
      target: { value: "x" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add note" }));

    expect(await screen.findByText("Runtime note is required.")).toBeInTheDocument();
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
      { key: "owner", label: "Owner", type: "text", required: false },
      { key: "notes", label: "Notes", type: "textarea", required: false },
    ],
    statuses: [
      { value: "planning", label: "Planning" },
      { value: "booked", label: "Booked" },
    ],
  };
}

function runtimeTimeline() {
  return {
    items: [
      {
        type: "runtime_record_created",
        createdAt: "2026-05-13T11:00:00Z",
        actor: "user-001",
        message: "Created runtime record",
        metadata: {},
      },
      {
        type: "runtime_status_changed",
        createdAt: "2026-05-13T11:05:00Z",
        actor: "user-001",
        message: "Changed status: planning -> booked",
        metadata: {
          previousStatus: "planning",
          newStatus: "booked",
        },
      },
      {
        type: "runtime_record_updated",
        createdAt: "2026-05-13T11:07:00Z",
        actor: "user-001",
        message: "Updated runtime record fields.",
        metadata: {
          changedFields: ["destination", "notes"],
        },
      },
      {
        type: "runtime_note_added",
        createdAt: "2026-05-13T11:10:00Z",
        actor: "user-001",
        message: "Added note: Flight booked for June.",
        metadata: {
          note: "Flight booked for June.",
        },
      },
    ],
  };
}
