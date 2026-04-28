import type { ApplicationTimelineEntry } from "../types/job-search";

export const inputStyle = {
  width: "100%",
  border: "1px solid #cbd5e1",
  borderRadius: 10,
  padding: "0.75rem 0.85rem",
  font: "inherit",
  boxSizing: "border-box" as const,
  backgroundColor: "#ffffff",
};

export const panelStyle = {
  border: "1px dashed #cbd5e1",
  borderRadius: 16,
  padding: "1rem 1.1rem",
  backgroundColor: "#ffffff",
};

export const primaryButtonStyle = {
  border: "none",
  borderRadius: 10,
  padding: "0.75rem 1rem",
  backgroundColor: "#0f766e",
  color: "#ffffff",
  fontWeight: 700,
};

/**
 * Keeps one visual style map for statuses so cards and selectors stay consistent.
 */
export function getStatusAppearance(status: string | null) {
  switch (status) {
    case "applied":
      return { backgroundColor: "#dbeafe", color: "#1d4ed8" };
    case "interview":
      return { backgroundColor: "#fef3c7", color: "#b45309" };
    case "offer":
      return { backgroundColor: "#dcfce7", color: "#166534" };
    case "rejected":
      return { backgroundColor: "#fee2e2", color: "#b91c1c" };
    case "saved":
      return { backgroundColor: "#e2e8f0", color: "#334155" };
    default:
      return { backgroundColor: "#f1f5f9", color: "#475569" };
  }
}

export function getStatusLabel(status: string | null) {
  switch (status) {
    case "saved":
      return "Saved";
    case "applied":
      return "Applied";
    case "interview":
      return "Interview";
    case "offer":
      return "Offer";
    case "rejected":
      return "Rejected";
    default:
      return "No status";
  }
}

export function getTimelineSourceLabel(source: string) {
  switch (source) {
    case "event":
      return "Domain event";
    case "note":
      return "Note";
    case "audit":
      return "Audit";
    default:
      return source;
  }
}

export function getTimelineEntryTitle(entry: ApplicationTimelineEntry) {
  if (entry.title?.trim()) {
    return entry.title;
  }

  switch (entry.entryType) {
    case "application.created":
      return "Application created";
    case "application.status_changed":
      return "Status changed";
    case "note.created":
      return "Note added";
    default:
      return entry.entryType;
  }
}

export function getTimelineMetaLabel(entry: ApplicationTimelineEntry) {
  switch (entry.entryType) {
    case "application.created":
      return "Creation event";
    case "application.status_changed":
      return "Status update";
    case "note.created":
      return "Note entry";
    default:
      return entry.entryType;
  }
}
