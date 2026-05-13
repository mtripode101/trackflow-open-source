import type { TemplateStatusPreview } from "../types/template-catalog";

export function TemplateStatusesTable({ statuses }: { statuses: TemplateStatusPreview[] }) {
  return (
    <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "0.95rem" }}>
      <thead>
        <tr style={{ textAlign: "left", color: "#475569" }}>
          <th style={{ padding: "0.75rem", borderBottom: "1px solid #e2e8f0" }}>Status</th>
          <th style={{ padding: "0.75rem", borderBottom: "1px solid #e2e8f0" }}>Label</th>
        </tr>
      </thead>
      <tbody>
        {statuses.map((status) => (
          <tr key={status.value}>
            <td style={{ padding: "0.75rem", borderBottom: "1px solid #f1f5f9", fontWeight: 600 }}>
              {status.value}
            </td>
            <td style={{ padding: "0.75rem", borderBottom: "1px solid #f1f5f9" }}>{status.label}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
