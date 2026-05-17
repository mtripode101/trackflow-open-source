import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { fetchRuntimeRecords } from "../api/runtime-api";
import { RuntimeRecordListPage, filterAndSortRuntimeRecords } from "./RuntimeRecordListPage";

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

  test("loads runtime records and renders them with list controls", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({
      records: [
        {
          publicId: "REC-200",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "planning",
          createdBy: "user-123",
          ownedBy: "user-123",
          createdAt: "2026-05-13T11:00:00Z",
          fieldValues: {
            destination: "Buenos Aires",
            owner: "Martin",
          },
        },
      ],
    });

    renderRuntimeListPage();

    await waitFor(() => expect(screen.getByText("Runtime records")).toBeInTheDocument());
    expect(screen.getByRole("link", { name: "Open runtime record REC-200" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/records/REC-200",
    );
    expect(screen.getByLabelText("Search runtime records")).toBeInTheDocument();
    expect(screen.getByLabelText("Filter runtime records by status")).toBeInTheDocument();
    expect(screen.getByLabelText("Sort runtime records")).toBeInTheDocument();
    expect(screen.getByText("Showing 1 of 1 runtime records.")).toBeInTheDocument();
    expect(screen.getAllByText("Owner").length).toBeGreaterThan(0);
    expect(screen.getByText("user-123")).toBeInTheDocument();
    expect(screen.getByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Create record" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/create",
    );
  });

  test("filters runtime records with lightweight search", async () => {
    const user = userEvent.setup();
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({ records: runtimeRecords() });

    renderRuntimeListPage();

    expect(await screen.findByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.getByText("Madrid")).toBeInTheDocument();

    await user.type(screen.getByLabelText("Search runtime records"), "madrid");

    expect(screen.queryByText("Buenos Aires")).not.toBeInTheDocument();
    expect(screen.getByText("Madrid")).toBeInTheDocument();
    expect(screen.getByText("Showing 1 of 2 runtime records.")).toBeInTheDocument();
  });

  test("filters runtime records by status", async () => {
    const user = userEvent.setup();
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({ records: runtimeRecords() });

    renderRuntimeListPage();

    expect(await screen.findByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.getByText("Madrid")).toBeInTheDocument();

    await user.selectOptions(screen.getByLabelText("Filter runtime records by status"), "booked");

    expect(screen.queryByText("Buenos Aires")).not.toBeInTheDocument();
    expect(screen.getByText("Madrid")).toBeInTheDocument();
    expect(screen.getByText("Showing 1 of 2 runtime records.")).toBeInTheDocument();
  });

  test("sorts runtime records oldest first", async () => {
    const user = userEvent.setup();
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({ records: runtimeRecords() });

    renderRuntimeListPage();

    expect(await screen.findByText("Buenos Aires")).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText("Sort runtime records"), "oldest");

    const recordLinks = screen.getAllByRole("link", { name: /Open runtime record/ });
    expect(recordLinks.map((link) => link.textContent)).toEqual(["REC-199", "REC-200"]);
  });

  test("renders no-results state when controls hide every record", async () => {
    const user = userEvent.setup();
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({ records: runtimeRecords() });

    renderRuntimeListPage();

    await user.type(await screen.findByLabelText("Search runtime records"), "does-not-exist");

    expect(screen.getByText("No matching runtime records.")).toBeInTheDocument();
    expect(screen.getByText("Adjust the search text or status filter to show records again.")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /Open runtime record/ })).not.toBeInTheDocument();
  });

  test("renders empty state when no records exist", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordsMock.mockResolvedValue({ records: [] });

    renderRuntimeListPage();

    expect(await screen.findByText("No runtime records yet.")).toBeInTheDocument();
    expect(screen.getByText("Create the first record to start using this template at runtime.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Create first record" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/create",
    );
  });

  test("renders blank preview values with placeholders", async () => {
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
            destination: "",
            owner: "Martin",
          },
        },
      ],
    });

    renderRuntimeListPage();

    expect(await screen.findByText("Runtime records")).toBeInTheDocument();
    expect(screen.getAllByText("--").length).toBeGreaterThan(0);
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

describe("filterAndSortRuntimeRecords", () => {
  test("searches public id, status, and visible field values", () => {
    const records = filterAndSortRuntimeRecords({
      records: runtimeRecords(),
      fields: activeTemplate().fields,
      searchTerm: "booked",
      statusFilter: "all",
      sortDirection: "newest",
    });

    expect(records.map((record) => record.publicId)).toEqual(["REC-199"]);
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
      { key: "owner", label: "Owner", type: "text", required: false },
      { key: "notes", label: "Notes", type: "textarea", required: false },
    ],
    statuses: [
      { value: "planning", label: "Planning" },
      { value: "booked", label: "Booked" },
    ],
  };
}

function runtimeRecords() {
  return [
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
      },
    },
    {
      publicId: "REC-199",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "booked",
      createdAt: "2026-05-12T10:00:00Z",
      fieldValues: {
        destination: "Madrid",
        owner: "Tincho",
      },
    },
  ];
}
