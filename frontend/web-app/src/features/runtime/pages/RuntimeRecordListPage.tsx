import { useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { TemplateLifecycleBadge } from "../../templates/components/TemplateLifecycleBadge";
import type { TemplateFieldPreview, TemplateStatusPreview } from "../../templates/types/template-catalog";
import { fetchRuntimeRecords } from "../api/runtime-api";
import { runtimeQueryKeys } from "../api/query-keys";
import { RuntimeRecordTable } from "../components/RuntimeRecordTable";
import { RuntimeStatePanel } from "../components/RuntimeStatePanel";
import type { RuntimeRecord } from "../types/runtime";

const pageWidthStyle = {
  maxWidth: 1040,
  margin: "0 auto",
  padding: "2rem",
  fontFamily: "system-ui",
} as const;

const panelStyle = {
  borderRadius: 18,
  border: "1px solid #dbeafe",
  backgroundColor: "#ffffff",
  padding: "1rem 1.1rem",
  boxShadow: "0 16px 40px -32px rgba(15, 23, 42, 0.45)",
} as const;

const primaryLinkStyle = {
  display: "inline-flex",
  alignItems: "center",
  borderRadius: 999,
  backgroundColor: "#0f766e",
  color: "#ffffff",
  padding: "0.65rem 0.95rem",
  textDecoration: "none",
  fontWeight: 700,
} as const;

type SortDirection = "newest" | "oldest";

export function RuntimeRecordListPage() {
  const { templateId } = useParams<{ templateId: string }>();
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");
  const [sortDirection, setSortDirection] = useState<SortDirection>("newest");

  const templateQuery = useQuery({
    queryKey: runtimeQueryKeys.template(templateId),
    queryFn: () => fetchTemplateDetail(templateId ?? ""),
    enabled: Boolean(templateId),
    retry: false,
  });

  const recordsQuery = useQuery({
    queryKey: runtimeQueryKeys.records(templateId),
    queryFn: () => fetchRuntimeRecords(templateId ?? ""),
    enabled: Boolean(templateId) && templateQuery.isSuccess && templateQuery.data.lifecycleStatus === "active",
    retry: false,
  });

  const visibleRecords = useMemo(() => {
    if (!recordsQuery.data || !templateQuery.data) {
      return [];
    }

    return filterAndSortRuntimeRecords({
      records: recordsQuery.data.records,
      fields: templateQuery.data.fields,
      searchTerm,
      statusFilter,
      sortDirection,
    });
  }, [recordsQuery.data, searchTerm, sortDirection, statusFilter, templateQuery.data]);

  const hasActiveListControls = searchTerm.trim() !== "" || statusFilter !== "all";

  const unavailableMessage = templateQuery.isError
    ? (templateQuery.error as Error).message
    : templateQuery.isSuccess && templateQuery.data.lifecycleStatus !== "active"
      ? "Only active templates can list runtime records."
      : recordsQuery.isError
        ? (recordsQuery.error as Error).message
        : undefined;

  return (
    <main style={pageWidthStyle}>
      <div style={{ marginBottom: "1.25rem" }}>
        <Link to="/app/templates" style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}>
          {"<-"} Back to templates
        </Link>
      </div>

      {templateQuery.isLoading ? (
        <RuntimeStatePanel title="Loading runtime template..." variant="loading">
          Preparing the runtime list and template metadata.
        </RuntimeStatePanel>
      ) : null}

      {unavailableMessage ? (
        <RuntimeStatePanel title="Runtime list unavailable." variant="error">
          {unavailableMessage}
        </RuntimeStatePanel>
      ) : null}

      {templateQuery.isSuccess && templateQuery.data.lifecycleStatus === "active" ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.6rem" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
              <h1 style={{ margin: 0, fontSize: "1.85rem", color: "#0f172a" }}>{templateQuery.data.name}</h1>
              <TemplateLifecycleBadge lifecycleStatus={templateQuery.data.lifecycleStatus} />
            </div>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>{templateQuery.data.description}</p>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
              <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
                Template ID: {templateQuery.data.templateId}
              </span>
              <Link to={`/app/runtime/templates/${templateQuery.data.templateId}/create`} style={primaryLinkStyle}>
                Create record
              </Link>
            </div>
          </header>

          {recordsQuery.isLoading ? (
            <RuntimeStatePanel title="Loading runtime records..." variant="loading">
              Fetching the newest records for this active template.
            </RuntimeStatePanel>
          ) : null}

          {recordsQuery.isSuccess && recordsQuery.data.records.length === 0 ? (
            <RuntimeStatePanel
              title="No runtime records yet."
              variant="empty"
              action={
                <Link to={`/app/runtime/templates/${templateQuery.data.templateId}/create`} style={primaryLinkStyle}>
                  Create first record
                </Link>
              }
            >
              Create the first record to start using this template at runtime.
            </RuntimeStatePanel>
          ) : null}

          {recordsQuery.isSuccess && recordsQuery.data.records.length > 0 ? (
            <section style={panelStyle}>
              <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.85rem" }}>
                <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Runtime records</h2>
                <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                  Search, filter, and sort the current records for this active template.
                </span>
              </div>

              <RuntimeListControls
                searchTerm={searchTerm}
                statusFilter={statusFilter}
                sortDirection={sortDirection}
                statuses={templateQuery.data.statuses}
                totalCount={recordsQuery.data.records.length}
                visibleCount={visibleRecords.length}
                onSearchTermChange={setSearchTerm}
                onStatusFilterChange={setStatusFilter}
                onSortDirectionChange={setSortDirection}
              />

              {visibleRecords.length === 0 ? (
                <RuntimeStatePanel title="No matching runtime records." variant="empty">
                  Adjust the search text or status filter to show records again.
                </RuntimeStatePanel>
              ) : (
                <RuntimeRecordTable
                  templateId={templateQuery.data.templateId}
                  records={visibleRecords}
                  fields={templateQuery.data.fields}
                  caption={buildListCaption(hasActiveListControls)}
                />
              )}
            </section>
          ) : null}
        </div>
      ) : null}
    </main>
  );
}

type RuntimeListControlsProps = {
  searchTerm: string;
  statusFilter: string;
  sortDirection: SortDirection;
  statuses: TemplateStatusPreview[];
  totalCount: number;
  visibleCount: number;
  onSearchTermChange: (value: string) => void;
  onStatusFilterChange: (value: string) => void;
  onSortDirectionChange: (value: SortDirection) => void;
};

function RuntimeListControls({
  searchTerm,
  statusFilter,
  sortDirection,
  statuses,
  totalCount,
  visibleCount,
  onSearchTermChange,
  onStatusFilterChange,
  onSortDirectionChange,
}: RuntimeListControlsProps) {
  return (
    <div
      style={{
        display: "grid",
        gap: "0.85rem",
        borderRadius: 14,
        border: "1px solid #e2e8f0",
        backgroundColor: "#f8fafc",
        padding: "0.9rem",
        marginBottom: "1rem",
      }}
    >
      <div style={{ display: "grid", gap: "0.85rem", gridTemplateColumns: "repeat(auto-fit, minmax(190px, 1fr))" }}>
        <label style={controlLabelStyle}>
          Search records
          <input
            type="search"
            value={searchTerm}
            onChange={(event) => onSearchTermChange(event.target.value)}
            placeholder="Public ID, status, or visible field"
            aria-label="Search runtime records"
            style={controlInputStyle}
          />
        </label>

        <label style={controlLabelStyle}>
          Status
          <select
            value={statusFilter}
            onChange={(event) => onStatusFilterChange(event.target.value)}
            aria-label="Filter runtime records by status"
            style={controlInputStyle}
          >
            <option value="all">All statuses</option>
            {statuses.map((status) => (
              <option key={status.value} value={status.value}>
                {status.label}
              </option>
            ))}
          </select>
        </label>

        <label style={controlLabelStyle}>
          Sort
          <select
            value={sortDirection}
            onChange={(event) => onSortDirectionChange(event.target.value as SortDirection)}
            aria-label="Sort runtime records"
            style={controlInputStyle}
          >
            <option value="newest">Newest first</option>
            <option value="oldest">Oldest first</option>
          </select>
        </label>
      </div>
      <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
        Showing {visibleCount} of {totalCount} runtime records.
      </span>
    </div>
  );
}

export function filterAndSortRuntimeRecords({
  records,
  fields,
  searchTerm,
  statusFilter,
  sortDirection,
}: {
  records: RuntimeRecord[];
  fields: TemplateFieldPreview[];
  searchTerm: string;
  statusFilter: string;
  sortDirection: SortDirection;
}) {
  const normalizedSearchTerm = searchTerm.trim().toLowerCase();
  const fieldKeys = fields.map((field) => field.key);

  return [...records]
    .filter((record) => statusFilter === "all" || record.status === statusFilter)
    .filter((record) => {
      if (normalizedSearchTerm === "") {
        return true;
      }

      const searchableValues = [
        record.publicId,
        record.status,
        ...fieldKeys.map((fieldKey) => record.fieldValues[fieldKey] ?? ""),
      ];

      return searchableValues.some((value) => value.toLowerCase().includes(normalizedSearchTerm));
    })
    .sort((left, right) => {
      const comparison = new Date(right.createdAt).getTime() - new Date(left.createdAt).getTime();
      return sortDirection === "newest" ? comparison : -comparison;
    });
}

const controlLabelStyle = {
  display: "grid",
  gap: "0.35rem",
  color: "#334155",
  fontSize: "0.88rem",
  fontWeight: 700,
} as const;

const controlInputStyle = {
  borderRadius: 10,
  border: "1px solid #cbd5e1",
  padding: "0.65rem 0.75rem",
  font: "inherit",
  color: "#0f172a",
  backgroundColor: "#ffffff",
} as const;

function buildListCaption(hasActiveListControls: boolean) {
  if (hasActiveListControls) {
    return "Filtered runtime records are shown below. Open a public ID to review its detail page.";
  }

  return "Runtime records are listed newest first. Open a public ID to review its detail page.";
}
