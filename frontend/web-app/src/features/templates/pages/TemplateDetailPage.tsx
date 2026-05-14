import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { fetchTemplateDetail } from "../api/templates-api";
import { TemplateFieldsTable } from "../components/TemplateFieldsTable";
import { TemplateLifecycleBadge } from "../components/TemplateLifecycleBadge";
import { TemplateStatusesTable } from "../components/TemplateStatusesTable";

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

export function TemplateDetailPage() {
  const { templateId } = useParams<{ templateId: string }>();

  const templateQuery = useQuery({
    queryKey: ["templates", "detail", templateId],
    queryFn: () => fetchTemplateDetail(templateId ?? ""),
    enabled: Boolean(templateId),
  });

  return (
    <main style={pageWidthStyle}>
      <div style={{ marginBottom: "1.25rem" }}>
        <Link to="/app/templates" style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}>
          {"<-"} Back to templates
        </Link>
      </div>

      {templateQuery.isLoading ? <div style={panelStyle}>Loading template detail...</div> : null}

      {templateQuery.isError ? (
        <div style={{ ...panelStyle, color: "#b91c1c", display: "grid", gap: "0.45rem" }}>
          <strong>Template preview unavailable.</strong>
          <span>{(templateQuery.error as Error).message}</span>
        </div>
      ) : null}

      {templateQuery.isSuccess ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.7rem" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
              <h1 style={{ margin: 0, fontSize: "1.9rem", color: "#0f172a" }}>{templateQuery.data.name}</h1>
              <TemplateLifecycleBadge lifecycleStatus={templateQuery.data.lifecycleStatus} />
            </div>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>{templateQuery.data.description}</p>
            <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
              Template ID: {templateQuery.data.templateId}
            </span>
            {templateQuery.data.lifecycleStatus === "active" ? (
              <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
                <Link
                  to={`/app/runtime/templates/${templateQuery.data.templateId}`}
                  style={{
                    display: "inline-flex",
                    alignItems: "center",
                    borderRadius: 999,
                    border: "1px solid #cbd5e1",
                    color: "#0f172a",
                    padding: "0.65rem 0.95rem",
                    textDecoration: "none",
                    fontWeight: 700,
                    backgroundColor: "#ffffff",
                  }}
                >
                  View runtime records
                </Link>
                <Link
                  to={`/app/runtime/templates/${templateQuery.data.templateId}/create`}
                  style={{
                    display: "inline-flex",
                    alignItems: "center",
                    borderRadius: 999,
                    backgroundColor: "#0f766e",
                    color: "#ffffff",
                    padding: "0.65rem 0.95rem",
                    textDecoration: "none",
                    fontWeight: 700,
                  }}
                >
                  Create runtime record
                </Link>
              </div>
            ) : null}
          </header>

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.8rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Fields</h2>
              <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                Read-only metadata preview for the template fields.
              </span>
            </div>
            <TemplateFieldsTable fields={templateQuery.data.fields} />
          </section>

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.8rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Statuses</h2>
              <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                Runtime-safe status options exposed by the active template metadata.
              </span>
            </div>
            <TemplateStatusesTable statuses={templateQuery.data.statuses} />
          </section>
        </div>
      ) : null}
    </main>
  );
}
