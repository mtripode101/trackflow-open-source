import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { fetchRuntimeRecord } from "../api/runtime-api";
import { RuntimeRecordDetailPage } from "./RuntimeRecordDetailPage";

vi.mock("../../templates/api/templates-api", () => ({
  fetchTemplateDetail: vi.fn(),
}));

vi.mock("../api/runtime-api", () => ({
  fetchRuntimeRecord: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);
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
      createdBy: "user-123",
      ownedBy: "user-123",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "Buenos Aires",
        owner: "Martin",
        notes: "Window seat",
      },
    });

    renderRuntimeRecordDetailPage();

    await waitFor(() =>
      expect(screen.getByText("REC-200")).toBeInTheDocument(),
    );
    expect(screen.getByText("planning")).toBeInTheDocument();
    expect(screen.getAllByText("user-123").length).toBeGreaterThan(0);
    expect(
      screen.getByText(
        "Ownership metadata identifies who created and currently owns this runtime record. It is not a permissions model.",
      ),
    ).toBeInTheDocument();
    expect(screen.getByText("Buenos Aires")).toBeInTheDocument();
    expect(screen.getByText("Martin")).toBeInTheDocument();
    expect(screen.getByText("Window seat")).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Activity timeline" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Record created")).toBeInTheDocument();
    expect(
      screen.getByText(
        "Created REC-200 from the active travel-planner template.",
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        "User-facing runtime activity for this record. Internal audit details stay separate from this timeline.",
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: /Back to runtime records/i }),
    ).toHaveAttribute("href", "/app/runtime/templates/travel-planner");
    expect(screen.getByRole("link", { name: "Create record" })).toHaveAttribute(
      "href",
      "/app/runtime/templates/travel-planner/create",
    );
  });

  test("renders blank field values with placeholders", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockResolvedValue({
      publicId: "REC-201",
      templateId: "travel-planner",
      templateVersion: 1,
      recordType: "trip",
      status: "planning",
      createdAt: "2026-05-13T11:00:00Z",
      fieldValues: {
        destination: "",
      },
    });

    renderRuntimeRecordDetailPage(
      "/app/runtime/templates/travel-planner/records/REC-201",
    );

    expect(await screen.findByText("REC-201")).toBeInTheDocument();
    expect(screen.getAllByText("Runtime system").length).toBeGreaterThan(0);
    expect(screen.getByText("--")).toBeInTheDocument();
    expect(
      screen.getByText(
        "Runtime values stored for this record. Blank values are shown as --.",
      ),
    ).toBeInTheDocument();
  });

  test("renders unavailable state when record is missing", async () => {
    fetchTemplateDetailMock.mockResolvedValue(activeTemplate());
    fetchRuntimeRecordMock.mockRejectedValue(
      new Error("Runtime record not found."),
    );

    renderRuntimeRecordDetailPage();

    expect(
      await screen.findByText("Runtime record unavailable."),
    ).toBeInTheDocument();
    expect(screen.getByText("Runtime record not found.")).toBeInTheDocument();
  });
});

function activeTemplate() {
  return {
    templateId: "travel-planner",
    name: "Travel Planner",
    description: "Plan trips.",
    lifecycleStatus: "active" as const,
    fields: [
      {
        key: "destination",
        label: "Destination",
        type: "text",
        required: true,
      },
      { key: "owner", label: "Owner", type: "text", required: false },
      { key: "notes", label: "Notes", type: "textarea", required: false },
    ],
    statuses: [{ value: "planning", label: "Planning" }],
  };
}
