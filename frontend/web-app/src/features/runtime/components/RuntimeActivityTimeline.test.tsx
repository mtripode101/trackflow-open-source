import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import {
  RuntimeActivityTimeline,
  type RuntimeActivityEntry,
} from "./RuntimeActivityTimeline";

describe("RuntimeActivityTimeline", () => {
  test("renders user-facing activity labels instead of raw internal event names", () => {
    render(
      <RuntimeActivityTimeline
        entries={[
          {
            id: "entry-1",
            type: "runtime_record_created",
            occurredAt: "2026-05-16T10:30:00Z",
            description:
              "Created REC-100 from the active travel-planner template.",
          },
          {
            id: "entry-2",
            type: "runtime_note_added",
            occurredAt: "2026-05-16T10:35:00Z",
            description: "Remember to confirm the hotel.",
            actorLabel: "Martin",
          },
        ]}
      />,
    );

    expect(
      screen.getByRole("heading", { name: "Activity timeline" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Note added")).toBeInTheDocument();
    expect(screen.getByText("Record created")).toBeInTheDocument();
    expect(
      screen.getByText("Remember to confirm the hotel."),
    ).toBeInTheDocument();
    expect(screen.getByText("Martin")).toBeInTheDocument();
    expect(screen.queryByText("runtime_note_added")).not.toBeInTheDocument();
  });

  test("orders activity newest first", () => {
    const entries: RuntimeActivityEntry[] = [
      {
        id: "older",
        type: "runtime_record_created",
        occurredAt: "2026-05-16T10:30:00Z",
        title: "Older activity",
      },
      {
        id: "newer",
        type: "runtime_record_updated",
        occurredAt: "2026-05-16T11:30:00Z",
        title: "Newer activity",
      },
    ];

    render(<RuntimeActivityTimeline entries={entries} />);

    const activityItems = screen.getAllByRole("listitem");
    expect(activityItems[0]).toHaveTextContent("Newer activity");
    expect(activityItems[1]).toHaveTextContent("Older activity");
  });

  test("renders a clean empty state", () => {
    render(<RuntimeActivityTimeline entries={[]} />);

    expect(screen.getByText("No activity yet.")).toBeInTheDocument();
    expect(
      screen.getByText(
        "Runtime activity will appear here after record changes, status updates, or notes.",
      ),
    ).toBeInTheDocument();
  });
});
