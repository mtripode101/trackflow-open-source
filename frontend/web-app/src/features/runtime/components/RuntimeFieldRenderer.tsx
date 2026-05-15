import type { TemplateFieldPreview } from "../../templates/types/template-catalog";
import type { RuntimeFieldValue } from "../types/runtime";

const inputStyle = {
  border: "1px solid #cbd5e1",
  borderRadius: 10,
  padding: "0.72rem 0.85rem",
  font: "inherit",
  backgroundColor: "#ffffff",
} as const;

type RuntimeFieldRendererProps = {
  field: TemplateFieldPreview;
  value: RuntimeFieldValue | "";
  errorMessage?: string;
  useNativeRequired?: boolean;
  onChange: (fieldKey: string, value: RuntimeFieldValue | "") => void;
};

export function RuntimeFieldRenderer({
  field,
  value,
  errorMessage,
  useNativeRequired = true,
  onChange,
}: RuntimeFieldRendererProps) {
  const labelText = `${field.label}${field.required ? " *" : ""}`;
  const selectOptions = field.options ?? [];
  const commonProps = {
    id: `runtime-field-${field.key}`,
    name: field.key,
    "aria-label": labelText,
    required: useNativeRequired && field.required,
    value,
    style: inputStyle,
  };

  return (
    <label style={{ display: "grid", gap: "0.4rem" }}>
      <span style={{ color: "#0f172a", fontWeight: 600 }}>{labelText}</span>

      {field.type === "textarea" ? (
        <textarea
          {...commonProps}
          rows={4}
          style={{ ...inputStyle, resize: "vertical" }}
          onChange={(event) => onChange(field.key, event.target.value)}
        />
      ) : null}

      {field.type === "select" ? (
        <select
          {...commonProps}
          disabled={selectOptions.length === 0}
          onChange={(event) => onChange(field.key, event.target.value)}
        >
          <option value="">
            {selectOptions.length === 0 ? "Select options are not configured yet" : "Select an option"}
          </option>
          {selectOptions.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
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
          {selectOptions.length === 0
            ? "Select fields need option metadata before they can be submitted from this runtime UI."
            : "Choose one of the configured template options."}
        </span>
      ) : null}

      {errorMessage ? (
        <span style={{ color: "#b91c1c", fontSize: "0.88rem" }}>{errorMessage}</span>
      ) : null}
    </label>
  );
}
