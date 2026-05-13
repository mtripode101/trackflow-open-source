import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { AppShell } from "./AppShell";
import { AuthContext, type AuthContextValue } from "../shared/auth/AuthProvider";
import { fetchActiveTemplates } from "../features/templates/api/templates-api";

vi.mock("../features/templates/api/templates-api", () => ({
  fetchActiveTemplates: vi.fn(),
}));

const fetchActiveTemplatesMock = vi.mocked(fetchActiveTemplates);

function renderAppShell() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
    },
  });

  const authValue: AuthContextValue = {
    status: "authenticated",
    user: {
      userId: "user-001",
      email: "alice@example.com",
      displayName: "Alice",
    },
    token: "token-123",
    login: async () => undefined,
    register: async () => undefined,
    logout: () => undefined,
  };

  return render(
    <QueryClientProvider client={queryClient}>
      <AuthContext.Provider value={authValue}>
        <MemoryRouter initialEntries={["/app/job-search"]}>
          <Routes>
            <Route path="/app" element={<AppShell />}>
              <Route path="job-search" element={<div>Job Search content</div>} />
            </Route>
          </Routes>
        </MemoryRouter>
      </AuthContext.Provider>
    </QueryClientProvider>,
  );
}

describe("AppShell", () => {
  beforeEach(() => {
    fetchActiveTemplatesMock.mockReset();
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("renders the active template catalog and marks Job Search as current", async () => {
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
        description: "Track projects and milestones.",
        lifecycleStatus: "active",
      },
    ]);

    renderAppShell();

    expect(screen.getByText("Loading templates...")).toBeInTheDocument();

    await waitFor(() => expect(screen.getByText("Project Tracker")).toBeInTheDocument());
    expect(screen.getByText("Current")).toBeInTheDocument();
    expect(screen.getByText("Project Tracker")).toBeInTheDocument();
    expect(screen.getByText("Available soon")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Templates" })).toBeInTheDocument();
    expect(screen.getByText("Job Search content")).toBeInTheDocument();
  });

  test("shows a compact error state when template loading fails", async () => {
    fetchActiveTemplatesMock.mockRejectedValue(new Error("boom"));

    renderAppShell();

    await waitFor(() =>
      expect(screen.getByText("Could not load active templates.")).toBeInTheDocument(),
    );
  });
});
