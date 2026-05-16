import type { TemplateFieldPreview } from "../../templates/types/template-catalog";
import type { RuntimeFieldValue } from "../types/runtime";

const inputStyle = {
  border: "1px solid #cbd5e1",
  borderRadius: 10,
  padding: "0.72rem 0.85rem",
  font: "inherit",
  backgroundColor: "#ffffff",
} as const;

const errorInputStyle = {
  borderColor: "#ef4444",
  boxShadow: "0 0 0 3px rgba(239, 68, 68, 0.12)",
} as const;

type RuntimeFieldRendererProps = {
  field: TemplateFieldPreview;
  value: RuntimeFieldValue | "";
  errorMessage?: string;
  onChange: (fieldKey: string, value: RuntimeFieldValue | "") => void;
};

export function RuntimeFieldRenderer({
  field,
  value,
  errorMessage,
  onChange,
}: RuntimeFieldRendererProps) {
  const labelText = `${field.label}${field.required ? " *" : ""}`;
  const inputId = `runtime-field-${field.key}`;
  const errorId = `${inputId}-error`;
  const describedBy = errorMessage ? errorId : undefined;
  const interactiveInputStyle = errorMessage ? { ...inputStyle, ...errorInputStyle } : inputStyle;
  const commonProps = {
    id: inputId,
    name: field.key,
    "aria-label": labelText,
    "aria-invalid": Boolean(errorMessage),
    "aria-describedby": describedBy,
    required: field.required,
    value,
    style: interactiveInputStyle,
  };

  return (
    <label style={{ display: "grid", gap: "0.4rem" }}>
      <span style={{ color: "#0f172a", fontWeight: 600 }}>{labelText}</span>

      {field.type === "textarea" ? (
        <textarea
          {...commonProps}
          rows={4}
          style={{ ...interactiveInputStyle, resize: "vertical" }}
          onChange={(event) => onChange(field.key, event.target.value)}
        />
      ) : null}

      {field.type === "select" ? (
        <select
          {...commonProps}
          disabled
          onChange={(event) => onChange(field.key, event.target.value)}
        >
          <option value="">Select options are not configured yet</option>
        </select>
      ) : null}

      {["text", "url", "date"].includes(field.type) ? (
        <input
          {...commonProps}
          type={field.type}
          onChange={(event) => onChange(field.key, event.target.value)}
        />
      ) : null}

      {field.type === "number" ? (
        <input
          {...commonProps}
          type="number"
          onChange={(event) => onChange(field.key, event.target.value)}
        />
      ) : null}

      {!["text", "textarea", "url", "date", "number", "select"].includes(field.type) ? (
        <input
          {...commonProps}
          type="text"
          disabled
          placeholder={`Unsupported field type: ${field.type}`}
          onChange={(event) => onChange(field.key, event.target.value)}
        />
      ) : null}

      {field.type === "select" ? (
        <span style={{ color: "#64748b", fontSize: "0.86rem" }}>
          Select fields need option metadata before they can be submitted from this foundation UI.
        </span>
      ) : null}

      {errorMessage ? (
        <span id={errorId} role="alert" style={{ color: "#b91c1c", fontSize: "0.88rem", fontWeight: 600 }}>
          {errorMessage}
        </span>
      ) : null}
    </label>
  );
}
