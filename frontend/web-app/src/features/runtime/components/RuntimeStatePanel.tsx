import type { ReactNode } from "react";

const basePanelStyle = {
  borderRadius: 18,
  border: "1px solid #dbeafe",
  backgroundColor: "#ffffff",
  padding: "1rem 1.1rem",
  boxShadow: "0 16px 40px -32px rgba(15, 23, 42, 0.45)",
} as const;

const variantStyles = {
  default: {
    border: "1px solid #dbeafe",
    backgroundColor: "#ffffff",
    color: "#0f172a",
  },
  loading: {
    border: "1px solid #bae6fd",
    backgroundColor: "#f0f9ff",
    color: "#075985",
  },
  empty: {
    border: "1px solid #e2e8f0",
    backgroundColor: "#f8fafc",
    color: "#334155",
  },
  error: {
    border: "1px solid #fecaca",
    backgroundColor: "#fef2f2",
    color: "#991b1b",
  },
  success: {
    border: "1px solid #bbf7d0",
    backgroundColor: "#f0fdf4",
    color: "#14532d",
  },
} as const;

type RuntimeStatePanelProps = {
  title: string;
  children?: ReactNode;
  variant?: keyof typeof variantStyles;
  action?: ReactNode;
};

export function RuntimeStatePanel({
  title,
  children,
  variant = "default",
  action,
}: RuntimeStatePanelProps) {
  const isError = variant === "error";
  const isLoading = variant === "loading";
  const isSuccess = variant === "success";

  return (
    <section
      role={isError ? "alert" : isLoading ? "status" : undefined}
      aria-live={isError || isLoading || isSuccess ? "polite" : undefined}
      style={{ ...basePanelStyle, ...variantStyles[variant], display: "grid", gap: "0.55rem" }}
    >
      <strong>{title}</strong>
      {children ? <div style={{ lineHeight: 1.6 }}>{children}</div> : null}
      {action ? <div style={{ marginTop: "0.2rem" }}>{action}</div> : null}
    </section>
  );
}
