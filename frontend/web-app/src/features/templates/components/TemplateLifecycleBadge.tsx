import type { TemplateLifecycleStatus } from "../types/template-catalog";

const LIFECYCLE_COPY: Record<TemplateLifecycleStatus, string> = {
  draft: "Draft",
  active: "Active",
  archived: "Archived",
};

const LIFECYCLE_STYLE: Record<TemplateLifecycleStatus, { background: string; color: string; border: string }> = {
  draft: {
    background: "#fff7ed",
    color: "#9a3412",
    border: "#fdba74",
  },
  active: {
    background: "#ecfeff",
    color: "#0f766e",
    border: "#99f6e4",
  },
  archived: {
    background: "#f8fafc",
    color: "#475569",
    border: "#cbd5e1",
  },
};

export function TemplateLifecycleBadge({ lifecycleStatus }: { lifecycleStatus: TemplateLifecycleStatus }) {
  const style = LIFECYCLE_STYLE[lifecycleStatus];

  return (
    <span
      style={{
        display: "inline-flex",
        alignItems: "center",
        borderRadius: 999,
        border: `1px solid ${style.border}`,
        backgroundColor: style.background,
        color: style.color,
        padding: "0.25rem 0.55rem",
        fontSize: "0.78rem",
        fontWeight: 700,
        letterSpacing: "0.04em",
        textTransform: "uppercase",
      }}
    >
      {LIFECYCLE_COPY[lifecycleStatus]}
    </span>
  );
}
