import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { TemplateListPage } from "./TemplateListPage";
import { fetchActiveTemplates } from "../api/templates-api";

vi.mock("../api/templates-api", () => ({
  fetchActiveTemplates: vi.fn(),
  fetchTemplateDetail: vi.fn(),
}));

const fetchActiveTemplatesMock = vi.mocked(fetchActiveTemplates);

function renderTemplateListPage() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
    },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>
        <TemplateListPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("TemplateListPage", () => {
  beforeEach(() => {
    fetchActiveTemplatesMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("renders the active template list with lifecycle badges", async () => {
    fetchActiveTemplatesMock.mockResolvedValue([
      {
        templateId: "job-search",
        templateVersion: 1,
        name: "Job Search",
        description: "Track job applications through statuses, notes, and timeline events.",
        lifecycleStatus: "active",
      },
      {
        templateId: "project-tracker",
        templateVersion: 1,
        name: "Project Tracker",
        description: "Track projects through planning, execution, review, and completion.",
        lifecycleStatus: "active",
      },
    ]);

    renderTemplateListPage();

    await waitFor(() => expect(screen.getByText("Project Tracker")).toBeInTheDocument());

    expect(screen.getAllByText("Active")).toHaveLength(2);
    expect(screen.getAllByRole("link", { name: "View detail" })).toHaveLength(2);
    expect(screen.getByRole("link", { name: "Create draft" })).toBeInTheDocument();
  });
});
