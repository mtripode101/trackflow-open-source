import { NavLink, Outlet } from "react-router-dom";
import { useAuth } from "../shared/auth/useAuth";

export function AppShell() {
  const { user, logout } = useAuth();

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
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "1rem",
            fontFamily: "system-ui",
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
      </header>

      <Outlet />
    </div>
  );
}
