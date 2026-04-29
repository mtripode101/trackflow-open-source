import type { ReactNode } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApplicationTimeline } from "./ApplicationTimeline";
import { fetchApplicationTimeline } from "../api/job-search-api";

vi.mock("../api/job-search-api", () => ({
  fetchApplicationTimeline: vi.fn(),
}));

function renderWithQueryClient(ui: ReactNode) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
    },
  });

  return render(<QueryClientProvider client={queryClient}>{ui}</QueryClientProvider>);
}

describe("ApplicationTimeline", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("does not fetch when hidden", () => {
    renderWithQueryClient(
      <ApplicationTimeline applicationId="app-001" isVisible={false} applicationStatus="saved" />,
    );

    expect(screen.queryByText("Timeline")).not.toBeInTheDocument();
    expect(fetchApplicationTimeline).not.toHaveBeenCalled();
  });

  it("renders empty state", async () => {
    vi.mocked(fetchApplicationTimeline).mockResolvedValue([]);

    renderWithQueryClient(
      <ApplicationTimeline applicationId="app-001" isVisible applicationStatus="saved" />,
    );

    expect(await screen.findByText("No timeline entries yet for this application.")).toBeInTheDocument();
  });

  it("renders timeline entries", async () => {
    vi.mocked(fetchApplicationTimeline).mockResolvedValue([
      {
        entryId: "evt-001",
        entryType: "application.created",
        source: "event",
        occurredAt: "2026-04-27T13:00:19Z",
        title: "Application created",
        description: "Created from the job search form.",
      },
    ]);

    renderWithQueryClient(
      <ApplicationTimeline applicationId="app-001" isVisible applicationStatus="saved" />,
    );

    expect(await screen.findByText("Application created")).toBeInTheDocument();
    expect(screen.getByText("Created from the job search form.")).toBeInTheDocument();
    await waitFor(() => {
      expect(fetchApplicationTimeline).toHaveBeenCalledWith("app-001");
    });
  });
});
