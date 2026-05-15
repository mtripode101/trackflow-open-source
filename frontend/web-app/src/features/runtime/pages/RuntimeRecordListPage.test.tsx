import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { fetchRuntimeRecords } from "../api/runtime-api";
import { RuntimeRecordListPage } from "./RuntimeRecordListPage";

vi.mock("../../templates/api/templates-api", () => ({
  fetchTemplateDetail: vi.fn(),
}));

vi.mock("../api/runtime-api", () => ({
  fetchRuntimeRecords: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);
const fetchRuntimeRecordsMock = vi.mocked(fetchRuntimeRecords);

function renderRuntimeListPage(initialEntry = "/app/runtime/templates/travel-planner") {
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
          <Route path="/app/runtime/templates/:templateId" element={<RuntimeRecordListPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("RuntimeRecordListPage", () => {
  beforeEach(() => {
    fetchTemplateDetailMock.mockReset();
    fetchRuntimeRecordsMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("loads runtime records and renders them", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({
      records: [
        {
          publicId: "REC-200",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "planning",
          createdAt: "2026-05-13T11:00:00Z",
          fieldValues: {
            destination: "Buenos Aires",
            owner: "Martin",
            phase: "planning",
          },
        },
      ],
    });

    renderRuntimeListPage();

    await waitFor(() => expect(screen.getByText("Runtime records")).toBeInTheDocument());
    expect(screen.getByRole("link", { name: "REC-200" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/records/REC-200",
    );
    expect(screen.getByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.getByText("Planning")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Create record" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/create",
    );
  });

  test("renders a stable placeholder for blank preview values", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({
      records: [
        {
          publicId: "REC-201",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "planning",
          createdAt: "2026-05-13T11:00:00Z",
          fieldValues: {
            destination: "Buenos Aires",
            phase: "planning",
            owner: "",
          },
        },
      ],
    });

    renderRuntimeListPage();

    expect(await screen.findByRole("link", { name: "REC-201" })).toBeInTheDocument();
    expect(screen.getByText("--")).toBeInTheDocument();
  });

  test("renders empty state when no records exist", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({ records: [] });

    renderRuntimeListPage();

    expect(await screen.findByText("No runtime records yet.")).toBeInTheDocument();
    expect(screen.getByText("Create the first record.")).toBeInTheDocument();
  });

  test("renders unavailable state when template detail fails", async () => {
    fetchTemplateDetailMock.mockRejectedValue(new Error("Template not found."));

    renderRuntimeListPage();

    expect(await screen.findByText("Runtime list unavailable.")).toBeInTheDocument();
    expect(screen.getByText("Template not found.")).toBeInTheDocument();
  });

  test("renders unavailable state for draft templates", async () => {
    fetchTemplateDetailMock.mockResolvedValue({
      ...activeTemplate(),
      lifecycleStatus: "draft",
    });

    renderRuntimeListPage();

    expect(await screen.findByText("Only active templates can list runtime records.")).toBeInTheDocument();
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
    ],
    statuses: [{ value: "planning", label: "Planning" }],
  };
}
