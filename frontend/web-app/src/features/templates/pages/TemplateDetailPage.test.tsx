import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { TemplateDetailPage } from "./TemplateDetailPage";
import { fetchTemplateDetail } from "../api/templates-api";

vi.mock("../api/templates-api", () => ({
  fetchActiveTemplates: vi.fn(),
  fetchTemplateDetail: vi.fn(),
}));

const fetchTemplateDetailMock = vi.mocked(fetchTemplateDetail);

function renderTemplateDetailPage() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
    },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={["/app/templates/job-search"]}>
        <Routes>
          <Route path="/app/templates/:templateId" element={<TemplateDetailPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("TemplateDetailPage", () => {
  beforeEach(() => {
    fetchTemplateDetailMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("renders template fields and statuses", async () => {
    fetchTemplateDetailMock.mockResolvedValue({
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
        },
      ],
      statuses: [
        {
          value: "saved",
          label: "Saved",
        },
      ],
    });

    renderTemplateDetailPage();

    await waitFor(() => expect(screen.getByText("Job Search")).toBeInTheDocument());

    expect(screen.getByText("Active")).toBeInTheDocument();
    expect(screen.getByText("company")).toBeInTheDocument();
    expect(screen.getByText("saved")).toBeInTheDocument();
  });

  test("shows a graceful error state when template detail is missing", async () => {
    fetchTemplateDetailMock.mockRejectedValue(new Error("Template not found."));

    renderTemplateDetailPage();

    await waitFor(() =>
      expect(screen.getByText("Template preview unavailable.")).toBeInTheDocument(),
    );
    expect(screen.getByText("Template not found.")).toBeInTheDocument();
  });
});
