import { RuntimeStatePanel } from "./RuntimeStatePanel";

export type RuntimeActivityEntryType =
  | "runtime_record_created"
  | "runtime_record_updated"
  | "runtime_status_changed"
  | "runtime_note_added"
  | "runtime_audit_entry";

export type RuntimeActivityEntry = {
  id: string;
  type: RuntimeActivityEntryType;
  occurredAt: string;
  title?: string;
  description?: string;
  actorLabel?: string;
};

type RuntimeActivityTimelineProps = {
  entries: RuntimeActivityEntry[];
};

const timelinePanelStyle = {
  borderRadius: 18,
  border: "1px solid #dbeafe",
  backgroundColor: "#ffffff",
  padding: "1rem 1.1rem",
  boxShadow: "0 16px 40px -32px rgba(15, 23, 42, 0.45)",
} as const;

const timelineListStyle = {
  listStyle: "none",
  margin: 0,
  padding: 0,
  display: "grid",
  gap: "0.85rem",
} as const;

const timelineItemStyle = {
  border: "1px solid #e2e8f0",
  borderRadius: 14,
  backgroundColor: "#f8fafc",
  padding: "0.9rem",
  display: "grid",
  gap: "0.45rem",
} as const;

const eventLabelStyle = {
  display: "inline-flex",
  width: "fit-content",
  borderRadius: 999,
  border: "1px solid #cbd5e1",
  backgroundColor: "#ffffff",
  padding: "0.22rem 0.55rem",
  color: "#334155",
  fontSize: "0.78rem",
  fontWeight: 800,
  letterSpacing: "0.01em",
} as const;

/**
 * User-facing runtime activity timeline.
 *
 * This component intentionally renders readable runtime activity semantics instead
 * of exposing raw internal audit/event identifiers. It is still record-centric for
 * Sprint 10, but the UI labels avoid implying that timeline activity can only ever
 * belong to one permanently flat runtime record.
 */
export function RuntimeActivityTimeline({
  entries,
}: RuntimeActivityTimelineProps) {
  const sortedEntries = [...entries].sort((left, right) => {
    return (
      new Date(right.occurredAt).getTime() - new Date(left.occurredAt).getTime()
    );
  });

  return (
    <section
      style={timelinePanelStyle}
      aria-labelledby="runtime-activity-timeline-heading"
    >
      <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.85rem" }}>
        <h2
          id="runtime-activity-timeline-heading"
          style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}
        >
          Activity timeline
        </h2>
        <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
          User-facing runtime activity for this record. Internal audit details
          stay separate from this timeline.
        </span>
      </div>

      {sortedEntries.length === 0 ? (
        <RuntimeStatePanel title="No activity yet." variant="empty">
          Runtime activity will appear here after record changes, status
          updates, or notes.
        </RuntimeStatePanel>
      ) : (
        <ol style={timelineListStyle} aria-label="Runtime activity timeline">
          {sortedEntries.map((entry) => {
            const presentation = activityPresentation(entry);
            return (
              <li key={entry.id} style={timelineItemStyle}>
                <div
                  style={{
                    display: "flex",
                    gap: "0.6rem",
                    flexWrap: "wrap",
                    alignItems: "center",
                  }}
                >
                  <span style={eventLabelStyle}>{presentation.label}</span>
                  <time
                    dateTime={entry.occurredAt}
                    style={{ color: "#64748b", fontSize: "0.85rem" }}
                  >
                    {formatActivityTimestamp(entry.occurredAt)}
                  </time>
                </div>
                <strong style={{ color: "#0f172a" }}>
                  {entry.title ?? presentation.title}
                </strong>
                <p
                  style={{
                    margin: 0,
                    color: "#475569",
                    lineHeight: 1.55,
                    whiteSpace: "pre-wrap",
                  }}
                >
                  {entry.description ?? presentation.description}
                </p>
                <span style={{ color: "#64748b", fontSize: "0.82rem" }}>
                  {entry.actorLabel ?? "Runtime system"}
                </span>
              </li>
            );
          })}
        </ol>
      )}
    </section>
  );
}

function activityPresentation(entry: RuntimeActivityEntry) {
  switch (entry.type) {
    case "runtime_record_created":
      return {
        label: "Record created",
        title: "Runtime record created",
        description: "The runtime record was created from the active template.",
      };
    case "runtime_record_updated":
      return {
        label: "Record updated",
        title: "Runtime record updated",
        description: "Runtime field values were updated.",
      };
    case "runtime_status_changed":
      return {
        label: "Status changed",
        title: "Runtime status changed",
        description: "The runtime record status changed.",
      };
    case "runtime_note_added":
      return {
        label: "Note added",
        title: "Runtime note added",
        description: "A note was added to the runtime record.",
      };
    case "runtime_audit_entry":
      return {
        label: "Audit reference",
        title: "Runtime audit reference",
        description: "A backend audit entry exists for this runtime record.",
      };
  }
}

function formatActivityTimestamp(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return date.toLocaleString("en-US", {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}
