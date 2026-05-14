import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { fetchActiveTemplates } from "../api/templates-api";
import { TemplateLifecycleBadge } from "../components/TemplateLifecycleBadge";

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

export function TemplateListPage() {
  const templatesQuery = useQuery({
    queryKey: ["templates", "active"],
    queryFn: fetchActiveTemplates,
  });

  return (
    <main style={pageWidthStyle}>
      <header style={{ display: "grid", gap: "0.55rem", marginBottom: "1.5rem" }}>
        <p
          style={{
            margin: 0,
            fontSize: "0.85rem",
            fontWeight: 700,
            letterSpacing: "0.08em",
            textTransform: "uppercase",
            color: "#0f766e",
          }}
        >
          Template Admin Preview
        </p>
        <h1 style={{ margin: 0, fontSize: "2rem", color: "#0f172a" }}>Templates</h1>
        <p style={{ margin: 0, maxWidth: 760, lineHeight: 1.6, color: "#475569" }}>
          Review the active runtime-safe templates, their lifecycle state, and their metadata
          detail without opening any builder or editing flow.
        </p>
        <div>
          <Link
            to="/app/templates/new"
            style={{
              display: "inline-flex",
              alignItems: "center",
              borderRadius: 999,
              backgroundColor: "#0f766e",
              color: "#ffffff",
              padding: "0.7rem 1rem",
              textDecoration: "none",
              fontWeight: 700,
            }}
          >
            Create draft
          </Link>
        </div>
      </header>

      {templatesQuery.isLoading ? <div style={panelStyle}>Loading templates...</div> : null}

      {templatesQuery.isError ? (
        <div style={{ ...panelStyle, color: "#b91c1c" }}>
          {(templatesQuery.error as Error).message}
        </div>
      ) : null}

      {templatesQuery.isSuccess && templatesQuery.data.length === 0 ? (
        <div style={panelStyle}>No active templates are available right now.</div>
      ) : null}

      {templatesQuery.isSuccess && templatesQuery.data.length > 0 ? (
        <div style={{ display: "grid", gap: "1rem" }}>
          {templatesQuery.data.map((template) => (
            <article key={template.templateId} style={panelStyle}>
              <div
                style={{
                  display: "flex",
                  alignItems: "flex-start",
                  justifyContent: "space-between",
                  gap: "1rem",
                  flexWrap: "wrap",
                }}
              >
                <div style={{ display: "grid", gap: "0.45rem" }}>
                  <div style={{ display: "flex", alignItems: "center", gap: "0.7rem", flexWrap: "wrap" }}>
                    <h2 style={{ margin: 0, fontSize: "1.2rem", color: "#0f172a" }}>{template.name}</h2>
                    <TemplateLifecycleBadge lifecycleStatus={template.lifecycleStatus} />
                  </div>
                  <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>{template.description}</p>
                  <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
                    Template ID: {template.templateId} | Version {template.templateVersion}
                  </span>
                </div>

                <Link
                  to={`/app/runtime/templates/${template.templateId}`}
                  style={{
                    alignSelf: "center",
                    borderRadius: 999,
                    border: "1px solid #cbd5e1",
                    padding: "0.6rem 0.95rem",
                    textDecoration: "none",
                    color: "#0f172a",
                    fontWeight: 600,
                    backgroundColor: "#ffffff",
                  }}
                >
                  View runtime
                </Link>
                <Link
                  to={`/app/templates/${template.templateId}`}
                  style={{
                    alignSelf: "center",
                    borderRadius: 999,
                    border: "1px solid #cbd5e1",
                    padding: "0.6rem 0.95rem",
                    textDecoration: "none",
                    color: "#0f172a",
                    fontWeight: 600,
                    backgroundColor: "#ffffff",
                  }}
                >
                  View detail
                </Link>
                <Link
                  to={`/app/runtime/templates/${template.templateId}/create`}
                  style={{
                    alignSelf: "center",
                    borderRadius: 999,
                    backgroundColor: "#0f766e",
                    padding: "0.6rem 0.95rem",
                    textDecoration: "none",
                    color: "#ffffff",
                    fontWeight: 700,
                  }}
                >
                  Create record
                </Link>
              </div>
            </article>
          ))}
        </div>
      ) : null}
    </main>
  );
}
