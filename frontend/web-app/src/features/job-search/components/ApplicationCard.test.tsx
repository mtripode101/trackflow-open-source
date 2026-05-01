import { useState } from "react";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ApplicationCard } from "./ApplicationCard";
import type { ApplicationItem, JobSearchStatusOption } from "../types/job-search";

vi.mock("./ApplicationTimeline", () => ({
  ApplicationTimeline: ({
    applicationId,
    isVisible,
  }: {
    applicationId: string;
    isVisible: boolean;
  }) =>
    isVisible ? <div>Timeline visible for {applicationId}</div> : null,
}));

const application: ApplicationItem = {
  applicationId: "app-001",
  publicId: "APP-001",
  title: "Backend Engineer @ Acme",
  company: "Acme",
  role: "Backend Engineer",
  status: "saved",
  createdAt: "2026-04-27T13:00:19Z",
  updatedAt: "2026-04-27T13:00:19Z",
};

const statusOptions: JobSearchStatusOption[] = [
  { value: "saved", label: "Saved from template" },
  { value: "applied", label: "Applied" },
];

function ApplicationCardHarness({
  onStatusSubmit,
  onNoteSubmit,
}: {
  onStatusSubmit: () => void;
  onNoteSubmit: (text: string) => Promise<void>;
}) {
  const [statusDraft, setStatusDraft] = useState(application.status ?? "");

  return (
    <ApplicationCard
      application={application}
      statusDraft={statusDraft}
      statusOptions={statusOptions}
      isLoadingStatusOptions={false}
      isUpdatingStatus={false}
      isAddingNote={false}
      onStatusDraftChange={setStatusDraft}
      onStatusSubmit={onStatusSubmit}
      onNoteSubmit={onNoteSubmit}
    />
  );
}

describe("ApplicationCard", () => {
  it("renders company, role, and the current status label from template metadata", () => {
    render(
      <ApplicationCardHarness
        onStatusSubmit={vi.fn()}
        onNoteSubmit={vi.fn().mockResolvedValue(undefined)}
      />,
    );

    expect(screen.getByText("Acme")).toBeInTheDocument();
    expect(screen.getByText("Backend Engineer")).toBeInTheDocument();
    expect(screen.getByText("Saved from template", { selector: "span" })).toBeInTheDocument();
  });

  it("keeps status update disabled when selected status matches the current status", () => {
    render(
      <ApplicationCardHarness
        onStatusSubmit={vi.fn()}
        onNoteSubmit={vi.fn().mockResolvedValue(undefined)}
      />,
    );

    expect(screen.getByRole("button", { name: "Update status" })).toBeDisabled();
  });

  it("calls the status handler when the selected status changes", () => {
    const handleStatusSubmit = vi.fn();

    render(
      <ApplicationCardHarness
        onStatusSubmit={handleStatusSubmit}
        onNoteSubmit={vi.fn().mockResolvedValue(undefined)}
      />,
    );

    fireEvent.change(screen.getByLabelText("Change status"), {
      target: { value: "applied" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Update status" }));

    expect(handleStatusSubmit).toHaveBeenCalledTimes(1);
  });

  it("calls the note handler when note text exists", async () => {
    const handleNoteSubmit = vi.fn().mockResolvedValue(undefined);

    render(
      <ApplicationCardHarness
        onStatusSubmit={vi.fn()}
        onNoteSubmit={handleNoteSubmit}
      />,
    );

    fireEvent.change(screen.getByPlaceholderText("Add a quick note for this application"), {
      target: { value: "Follow up tomorrow." },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add note" }));

    await waitFor(() => {
      expect(handleNoteSubmit).toHaveBeenCalledWith("Follow up tomorrow.");
    });
  });
});
