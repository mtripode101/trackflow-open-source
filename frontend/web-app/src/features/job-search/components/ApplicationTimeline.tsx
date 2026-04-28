import { useQuery } from "@tanstack/react-query";
import { fetchApplicationTimeline } from "../api/job-search-api";
import { jobSearchQueryKeys } from "../api/query-keys";
import { formatDate } from "../utils/format";
import {
  getStatusLabel,
  getTimelineEntryTitle,
  getTimelineMetaLabel,
  getTimelineSourceLabel,
  panelStyle,
} from "../utils/presentation";

type ApplicationTimelineProps = {
  applicationId: string;
  isVisible: boolean;
  applicationStatus: string | null;
};

export function ApplicationTimeline({
  applicationId,
  isVisible,
  applicationStatus,
}: ApplicationTimelineProps) {
  // Load the timeline lazily so a long list of applications does not fetch every history upfront.
  const timelineQuery = useQuery({
    queryKey: jobSearchQueryKeys.timeline(applicationId),
    queryFn: () => fetchApplicationTimeline(applicationId),
    enabled: isVisible,
  });

  if (!isVisible) {
    return null;
  }

  if (timelineQuery.isLoading) {
    return <div style={{ ...panelStyle, marginTop: "0.85rem" }}>Loading timeline...</div>;
  }

  if (timelineQuery.isError) {
    return (
      <div style={{ ...panelStyle, marginTop: "0.85rem", color: "#b91c1c" }}>
        {(timelineQuery.error as Error).message}
      </div>
    );
  }

  if (!timelineQuery.data || timelineQuery.data.length === 0) {
    return (
      <div style={{ ...panelStyle, marginTop: "0.85rem" }}>
        No timeline entries yet for this application.
      </div>
    );
  }

  return (
    <div style={{ ...panelStyle, marginTop: "0.85rem", display: "grid", gap: "0.75rem" }}>
      <div style={{ display: "grid", gap: "0.2rem" }}>
        <strong style={{ fontSize: "0.95rem" }}>Timeline</strong>
        <span style={{ color: "#64748b", fontSize: "0.85rem" }}>
          Latest visible status: {getStatusLabel(applicationStatus)}
        </span>
      </div>

      {timelineQuery.data.map((entry) => (
        <article
          key={entry.entryId}
          style={{
            display: "grid",
            gap: "0.25rem",
            borderBottom: "1px solid #e2e8f0",
            paddingBottom: "0.65rem",
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: "0.55rem", flexWrap: "wrap" }}>
            <strong>{getTimelineEntryTitle(entry)}</strong>
            <span
              style={{
                borderRadius: 999,
                padding: "0.15rem 0.55rem",
                backgroundColor: "#f1f5f9",
                color: "#334155",
                fontSize: "0.78rem",
                fontWeight: 700,
              }}
            >
              {getTimelineSourceLabel(entry.source)}
            </span>
          </div>

          <span style={{ fontSize: "0.9rem", color: "#475569" }}>{entry.description}</span>
          <span style={{ fontSize: "0.85rem", color: "#64748b" }}>
            {getTimelineMetaLabel(entry)} | {formatDate(entry.occurredAt)}
          </span>
        </article>
      ))}
    </div>
  );
}
