import type { TemplateFieldPreview } from "../types/template-catalog";

export function TemplateFieldsTable({ fields }: { fields: TemplateFieldPreview[] }) {
  return (
    <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "0.95rem" }}>
      <thead>
        <tr style={{ textAlign: "left", color: "#475569" }}>
          <th style={{ padding: "0.75rem", borderBottom: "1px solid #e2e8f0" }}>Field</th>
          <th style={{ padding: "0.75rem", borderBottom: "1px solid #e2e8f0" }}>Label</th>
          <th style={{ padding: "0.75rem", borderBottom: "1px solid #e2e8f0" }}>Type</th>
          <th style={{ padding: "0.75rem", borderBottom: "1px solid #e2e8f0" }}>Required</th>
        </tr>
      </thead>
      <tbody>
        {fields.map((field) => (
          <tr key={field.key}>
            <td style={{ padding: "0.75rem", borderBottom: "1px solid #f1f5f9", fontWeight: 600 }}>
              {field.key}
            </td>
            <td style={{ padding: "0.75rem", borderBottom: "1px solid #f1f5f9" }}>{field.label}</td>
            <td style={{ padding: "0.75rem", borderBottom: "1px solid #f1f5f9" }}>{field.type}</td>
            <td style={{ padding: "0.75rem", borderBottom: "1px solid #f1f5f9" }}>
              {field.required ? "Yes" : "No"}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
