import { useState } from "react";
import type { ApplicationItem } from "../types/job-search";
import { inputStyle, panelStyle, primaryButtonStyle } from "../ui/styles";
import { formatDate } from "../utils/format";
import { ApplicationTimeline } from "./ApplicationTimeline";

const statusOptions = ["saved", "applied", "interview", "offer", "rejected"];

type ApplicationCardProps = {
  application: ApplicationItem;
  statusDraft: string;
  isUpdatingStatus: boolean;
  isAddingNote: boolean;
  statusErrorMessage?: string;
  noteErrorMessage?: string;
  noteSuccessMessage?: string;
  onStatusDraftChange: (value: string) => void;
  onStatusSubmit: () => void;
  onNoteSubmit: (text: string) => Promise<void>;
};

export function ApplicationCard({
  application,
  statusDraft,
  isUpdatingStatus,
  isAddingNote,
  statusErrorMessage,
  noteErrorMessage,
  noteSuccessMessage,
  onStatusDraftChange,
  onStatusSubmit,
  onNoteSubmit,
}: ApplicationCardProps) {
  const [noteText, setNoteText] = useState("");
  const [timelineVisible, setTimelineVisible] = useState(false);

  async function handleNoteSubmit() {
    if (!noteText.trim()) {
      return;
    }

    try {
      await onNoteSubmit(noteText);
      setNoteText("");
    } catch {
      // Keep the note text so the user can retry without rewriting it.
    }
  }

  return (
    <article
      style={{
        border: "1px solid #d1d5db",
        borderRadius: 16,
        padding: "1rem 1.1rem",
        backgroundColor: "#ffffff",
        boxShadow: "0 8px 30px rgba(15, 23, 42, 0.05)",
      }}
    >
      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          gap: "1rem",
          flexWrap: "wrap",
          marginBottom: "0.4rem",
        }}
      >
        <strong style={{ fontSize: "1rem" }}>{application.company}</strong>
        <span
          style={{
            display: "inline-flex",
            alignItems: "center",
            borderRadius: 999,
            padding: "0.2rem 0.65rem",
            backgroundColor: "#dcfce7",
            color: "#166534",
            fontSize: "0.85rem",
            fontWeight: 700,
            textTransform: "capitalize",
          }}
        >
          {application.status ?? "No status"}
        </span>
      </div>

      <p style={{ margin: "0 0 0.35rem", fontWeight: 600 }}>{application.role}</p>
      <p style={{ margin: "0 0 0.35rem", color: "#475569" }}>{application.publicId}</p>
      <p style={{ margin: 0, color: "#64748b", fontSize: "0.9rem" }}>
        Created: {formatDate(application.createdAt)}
      </p>

      <div
        style={{
          display: "flex",
          alignItems: "end",
          gap: "0.75rem",
          flexWrap: "wrap",
          marginTop: "0.85rem",
        }}
      >
        <label style={{ display: "grid", gap: "0.3rem", minWidth: 180 }}>
          <span style={{ fontSize: "0.9rem", color: "#475569" }}>Change status</span>
          <select
            value={statusDraft}
            onChange={(event) => onStatusDraftChange(event.target.value)}
            style={inputStyle}
          >
            <option value="" disabled>
              Select status
            </option>
            {statusOptions.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </select>
        </label>

        <button
          type="button"
          onClick={onStatusSubmit}
          disabled={isUpdatingStatus || !statusDraft || statusDraft === (application.status ?? "")}
          style={{
            ...primaryButtonStyle,
            cursor: isUpdatingStatus ? "wait" : "pointer",
          }}
        >
          {isUpdatingStatus ? "Updating..." : "Update status"}
        </button>

        <button
          type="button"
          onClick={() => setTimelineVisible((current) => !current)}
          style={{
            border: "1px solid #cbd5e1",
            borderRadius: 10,
            padding: "0.75rem 1rem",
            backgroundColor: "#ffffff",
            cursor: "pointer",
          }}
        >
          {timelineVisible ? "Hide timeline" : "Show timeline"}
        </button>
      </div>

      {statusErrorMessage ? (
        <div style={{ ...panelStyle, color: "#b91c1c", marginTop: "0.85rem" }}>
          {statusErrorMessage}
        </div>
      ) : null}

      <div style={{ display: "grid", gap: "0.5rem", marginTop: "0.85rem" }}>
        <label style={{ display: "grid", gap: "0.3rem" }}>
          <span style={{ fontSize: "0.9rem", color: "#475569" }}>Add note</span>
          <textarea
            value={noteText}
            onChange={(event) => setNoteText(event.target.value)}
            rows={3}
            style={{ ...inputStyle, resize: "vertical" }}
            placeholder="Add a quick note for this application"
          />
        </label>

        <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
          <button
            type="button"
            onClick={handleNoteSubmit}
            disabled={isAddingNote || !noteText.trim()}
            style={{
              ...primaryButtonStyle,
              cursor: isAddingNote ? "wait" : "pointer",
            }}
          >
            {isAddingNote ? "Saving note..." : "Add note"}
          </button>

          {noteErrorMessage ? <span style={{ color: "#b91c1c" }}>{noteErrorMessage}</span> : null}
          {noteSuccessMessage ? <span style={{ color: "#0f766e" }}>{noteSuccessMessage}</span> : null}
        </div>
      </div>

      <ApplicationTimeline applicationId={application.applicationId} isVisible={timelineVisible} />
    </article>
  );
}
