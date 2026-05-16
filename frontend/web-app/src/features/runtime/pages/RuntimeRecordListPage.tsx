import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { TemplateLifecycleBadge } from "../../templates/components/TemplateLifecycleBadge";
import { fetchRuntimeRecords } from "../api/runtime-api";
import { runtimeQueryKeys } from "../api/query-keys";
import { RuntimeRecordTable } from "../components/RuntimeRecordTable";
import { RuntimeStatePanel } from "../components/RuntimeStatePanel";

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

export function RuntimeRecordListPage() {
  const { templateId } = useParams<{ templateId: string }>();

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
                  Newest records first with a minimal field preview.
                </span>
              </div>
              <RuntimeRecordTable
                templateId={templateQuery.data.templateId}
                records={recordsQuery.data.records}
                fields={templateQuery.data.fields}
              />
            </section>
          ) : null}
        </div>
      ) : null}
    </main>
  );
}
