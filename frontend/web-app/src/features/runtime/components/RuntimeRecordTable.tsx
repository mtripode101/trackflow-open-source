import { Link } from "react-router-dom";
import type { TemplateFieldPreview } from "../../templates/types/template-catalog";
import type { RuntimeRecord } from "../types/runtime";

type RuntimeRecordTableProps = {
  templateId: string;
  records: RuntimeRecord[];
  fields: TemplateFieldPreview[];
  caption?: string;
};

export function RuntimeRecordTable({ templateId, records, fields, caption }: RuntimeRecordTableProps) {
  const previewFields = fields.slice(0, 3);

  return (
    <div style={{ overflowX: "auto" }}>
      <table style={{ width: "100%", borderCollapse: "collapse", minWidth: 680 }}>
        <caption
          style={{
            textAlign: "left",
            color: "#64748b",
            fontSize: "0.9rem",
            marginBottom: "0.75rem",
            display: "block",
          }}
        >
          {caption ?? "Runtime records are listed newest first. Open a public ID to review its detail page."}
        </caption>
        <thead>
          <tr style={{ textAlign: "left", color: "#475569" }}>
            <th style={headerCellStyle}>Public ID</th>
            <th style={headerCellStyle}>Status</th>
            <th style={headerCellStyle}>Owner</th>
            <th style={headerCellStyle}>Created At</th>
            {previewFields.map((field) => (
              <th key={field.key} style={headerCellStyle}>
                {field.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {records.map((record) => (
            <tr key={record.publicId}>
              <td style={bodyCellStyle}>
                <Link
                  to={`/app/runtime/templates/${templateId}/records/${record.publicId}`}
                  aria-label={`Open runtime record ${record.publicId}`}
                  style={{ color: "#0f766e", textDecoration: "none", fontWeight: 700 }}
                >
                  {record.publicId}
                </Link>
              </td>
              <td style={bodyCellStyle}>
                <span
                  style={{
                    display: "inline-flex",
                    alignItems: "center",
                    borderRadius: 999,
                    border: "1px solid #cbd5e1",
                    backgroundColor: "#f8fafc",
                    padding: "0.22rem 0.55rem",
                    fontSize: "0.86rem",
                    fontWeight: 700,
                    color: "#334155",
                  }}
                >
                  {record.status}
                </span>
              </td>
              <td style={bodyCellStyle}>{formatOwnershipValue(record.ownedBy ?? record.createdBy)}</td>
              <td style={bodyCellStyle}>{formatCreatedAt(record.createdAt)}</td>
              {previewFields.map((field) => (
                <td key={`${record.publicId}-${field.key}`} style={bodyCellStyle}>
                  {formatPreviewValue(record.fieldValues[field.key])}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const headerCellStyle = {
  borderBottom: "1px solid #dbeafe",
  padding: "0.75rem 0.85rem",
  fontSize: "0.9rem",
  fontWeight: 700,
} as const;

const bodyCellStyle = {
  borderBottom: "1px solid #e2e8f0",
  padding: "0.85rem",
  color: "#0f172a",
  verticalAlign: "top",
} as const;

function formatOwnershipValue(value: string | null | undefined) {
  if (value === undefined || value === null || value.trim() === "") {
    return "Runtime system";
  }

  return value;
}

function formatPreviewValue(value: string | undefined) {
  if (value === undefined || value.trim() === "") {
    return "--";
  }

  return value;
}

function formatCreatedAt(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return date.toLocaleString("en-US", {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}