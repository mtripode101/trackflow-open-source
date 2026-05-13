import { useQuery } from "@tanstack/react-query";
import { NavLink, Outlet } from "react-router-dom";
import { useAuth } from "../shared/auth/useAuth";
import { fetchActiveTemplates } from "../features/templates/api/templates-api";

const CURRENT_TEMPLATE_ID = "job-search";

export function AppShell() {
  const { user, logout } = useAuth();
  const templatesQuery = useQuery({
    queryKey: ["templates", "active"],
    queryFn: fetchActiveTemplates,
  });

  return (
    <div
      style={{
        minHeight: "100vh",
        background:
          "linear-gradient(180deg, rgba(240,249,255,1) 0%, rgba(255,255,255,1) 32%)",
      }}
    >
      <header
        style={{
          borderBottom: "1px solid #dbeafe",
          backgroundColor: "rgba(255,255,255,0.92)",
          backdropFilter: "blur(10px)",
        }}
      >
        <div
          style={{
            maxWidth: 1040,
            margin: "0 auto",
            padding: "1rem 2rem",
            display: "grid",
            gap: "0.85rem",
            fontFamily: "system-ui",
          }}
        >
          <div
            style={{
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              gap: "1rem",
              flexWrap: "wrap",
            }}
          >
            <div style={{ display: "grid", gap: "0.2rem" }}>
              <span
                style={{
                  fontSize: "0.8rem",
                  fontWeight: 700,
                  letterSpacing: "0.08em",
                  textTransform: "uppercase",
                  color: "#0f766e",
                }}
              >
                TrackFlow
              </span>
              <strong style={{ fontSize: "1.1rem", color: "#0f172a" }}>Personal Workspace</strong>
            </div>

            <nav style={{ display: "flex", alignItems: "center", gap: "0.85rem", flexWrap: "wrap" }}>
              <NavLink
                to="/app/job-search"
                style={({ isActive }) => ({
                  color: isActive ? "#0f172a" : "#475569",
                  fontWeight: isActive ? 700 : 500,
                  textDecoration: "none",
                })}
              >
                Job Search
              </NavLink>
              <NavLink
                to="/app/templates"
                style={({ isActive }) => ({
                  color: isActive ? "#0f172a" : "#475569",
                  fontWeight: isActive ? 700 : 500,
                  textDecoration: "none",
                })}
              >
                Templates
              </NavLink>
              <span style={{ color: "#64748b", fontSize: "0.95rem" }}>
                {user?.displayName ?? user?.email}
              </span>
              <button
                type="button"
                onClick={logout}
                style={{
                  border: "1px solid #cbd5e1",
                  borderRadius: 999,
                  padding: "0.55rem 0.9rem",
                  backgroundColor: "#ffffff",
                  color: "#0f172a",
                  cursor: "pointer",
                }}
              >
                Logout
              </button>
            </nav>
          </div>

          <div style={{ display: "grid", gap: "0.45rem" }}>
            <span
              style={{
                color: "#64748b",
                fontSize: "0.82rem",
                fontWeight: 600,
                textTransform: "uppercase",
                letterSpacing: "0.06em",
              }}
            >
              Active templates
            </span>

            {templatesQuery.isLoading ? (
              <span style={{ color: "#0f766e", fontSize: "0.92rem" }}>Loading templates...</span>
            ) : null}

            {templatesQuery.isError ? (
              <span style={{ color: "#b91c1c", fontSize: "0.92rem" }}>
                Could not load active templates.
              </span>
            ) : null}

            {templatesQuery.isSuccess ? (
              <div style={{ display: "flex", flexWrap: "wrap", gap: "0.65rem" }}>
                {templatesQuery.data.map((template) => {
                  const isCurrent = template.templateId === CURRENT_TEMPLATE_ID;

                  return (
                    <span
                      key={template.templateId}
                      style={{
                        display: "inline-flex",
                        alignItems: "center",
                        gap: "0.45rem",
                        borderRadius: 999,
                        border: "1px solid #cbd5e1",
                        backgroundColor: isCurrent ? "#ecfeff" : "#ffffff",
                        color: "#0f172a",
                        padding: "0.45rem 0.7rem",
                        fontSize: "0.9rem",
                      }}
                      title={template.description}
                    >
                      <strong>{template.name}</strong>
                      <span style={{ color: isCurrent ? "#0f766e" : "#64748b", fontSize: "0.8rem" }}>
                        {isCurrent ? "Current" : "Available soon"}
                      </span>
                    </span>
                  );
                })}
              </div>
            ) : null}
          </div>
        </div>
      </header>

      <Outlet />
    </div>
  );
}
