import { useQuery } from "@tanstack/react-query";
import { fetchApplicationTimeline } from "../api/job-search-api";
import { panelStyle } from "../ui/styles";
import { formatDate } from "../utils/format";

type ApplicationTimelineProps = {
  applicationId: string;
  isVisible: boolean;
};

export function ApplicationTimeline({ applicationId, isVisible }: ApplicationTimelineProps) {
  // The query only runs when the user expands one timeline, which keeps the MVP UI cheap.
  const timelineQuery = useQuery({
    queryKey: ["application-timeline", applicationId],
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
      {timelineQuery.data.map((entry) => (
        <article key={entry.entryId} style={{ display: "grid", gap: "0.2rem" }}>
          <strong>{entry.title}</strong>
          <span style={{ fontSize: "0.9rem", color: "#475569" }}>{entry.description}</span>
          <span style={{ fontSize: "0.85rem", color: "#64748b" }}>
            {entry.entryType} · {formatDate(entry.occurredAt)}
          </span>
        </article>
      ))}
    </div>
  );
}
