import type { FormEvent } from "react";
import { RuntimeFieldRenderer } from "./RuntimeFieldRenderer";
import type { TemplateFieldPreview } from "../../templates/types/template-catalog";
import type { RuntimeFieldValue } from "../types/runtime";

const panelStyle = {
  borderRadius: 18,
  border: "1px solid #dbeafe",
  backgroundColor: "#ffffff",
  padding: "1rem 1.1rem",
  boxShadow: "0 16px 40px -32px rgba(15, 23, 42, 0.45)",
} as const;

const primaryButtonStyle = {
  border: "1px solid #0f766e",
  borderRadius: 10,
  backgroundColor: "#0f766e",
  color: "#ffffff",
  padding: "0.78rem 1rem",
  fontWeight: 700,
} as const;

type DynamicRuntimeFormProps = {
  fields: TemplateFieldPreview[];
  values: Record<string, RuntimeFieldValue | "">;
  fieldErrors: Record<string, string>;
  isSubmitting: boolean;
  onChange: (fieldKey: string, value: RuntimeFieldValue | "") => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
};

export function DynamicRuntimeForm({
  fields,
  values,
  fieldErrors,
  isSubmitting,
  onChange,
  onSubmit,
}: DynamicRuntimeFormProps) {
  const errorCount = Object.keys(fieldErrors).length;

  return (
    <section style={panelStyle}>
      <div style={{ display: "grid", gap: "0.25rem", marginBottom: "0.9rem" }}>
        <h2 style={{ margin: 0, fontSize: "1.12rem", color: "#0f172a" }}>Create runtime record</h2>
        <span style={{ color: "#64748b", fontSize: "0.92rem", lineHeight: 1.5 }}>
          Complete the fields defined by this active template. Required fields are marked with *.
        </span>
      </div>

      {errorCount > 0 ? (
        <div
          role="alert"
          style={{
            border: "1px solid #fecaca",
            borderRadius: 12,
            backgroundColor: "#fef2f2",
            color: "#991b1b",
            padding: "0.75rem 0.85rem",
            marginBottom: "0.95rem",
            fontWeight: 600,
          }}
        >
          Review {errorCount === 1 ? "the highlighted field" : "the highlighted fields"} before creating the record.
        </div>
      ) : null}

      <form onSubmit={onSubmit} style={{ display: "grid", gap: "0.95rem" }}>
        {fields.map((field) => (
          <RuntimeFieldRenderer
            key={field.key}
            field={field}
            value={values[field.key] ?? ""}
            errorMessage={fieldErrors[field.key]}
            onChange={onChange}
          />
        ))}

        <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
          <button
            type="submit"
            disabled={isSubmitting}
            aria-busy={isSubmitting}
            style={{
              ...primaryButtonStyle,
              cursor: isSubmitting ? "wait" : "pointer",
              opacity: isSubmitting ? 0.72 : 1,
            }}
          >
            {isSubmitting ? "Creating record..." : "Create record"}
          </button>
          {isSubmitting ? (
            <span role="status" style={{ color: "#64748b", fontSize: "0.92rem" }}>
              Saving runtime values...
            </span>
          ) : null}
        </div>
      </form>
    </section>
  );
}
