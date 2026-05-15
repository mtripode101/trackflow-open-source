import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { changeRuntimeRecordStatus, fetchRuntimeRecord } from "../api/runtime-api";
import { RuntimeRecordDetailPage } from "./RuntimeRecordDetailPage";

vi.mock("../../templates/api/templates-api", () => ({
  fetchTemplateDetail: vi.fn(),
}));

vi.mock("../api/runtime-api", () => ({
  changeRuntimeRecordStatus: vi.fn(),
  fetchRuntimeRecord: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);
const changeRuntimeRecordStatusMock = vi.mocked(changeRuntimeRecordStatus);
const fetchRuntimeRecordMock = vi.mocked(fetchRuntimeRecord);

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
    changeRuntimeRecordStatusMock.mockReset();
    fetchRuntimeRecordMock.mockReset();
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
  });

  test("renders unavailable state when record is missing", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockRejectedValue(new Error("Runtime record not found."));

    renderRuntimeRecordDetailPage();

    expect(await screen.findByText("Runtime record unavailable.")).toBeInTheDocument();
    expect(screen.getByText("Runtime record not found.")).toBeInTheDocument();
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
    changeRuntimeRecordStatusMock.mockRejectedValue(
      new Error("Runtime status is not defined by this template."),
    );

    renderRuntimeRecordDetailPage();

    await waitFor(() => expect(screen.getByLabelText("Target status")).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText("Target status"), { target: { value: "booked" } });
    fireEvent.click(screen.getByRole("button", { name: "Update status" }));

    expect(await screen.findByText("Runtime status is not defined by this template.")).toBeInTheDocument();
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
