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
  return (
    <section style={panelStyle}>
      <h2 style={{ marginTop: 0, fontSize: "1.12rem", color: "#0f172a" }}>Create runtime record</h2>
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

        <div>
          <button
            type="submit"
            disabled={isSubmitting}
            style={{
              ...primaryButtonStyle,
              cursor: isSubmitting ? "wait" : "pointer",
              opacity: isSubmitting ? 0.72 : 1,
            }}
          >
            {isSubmitting ? "Creating..." : "Create record"}
          </button>
        </div>
      </form>
    </section>
  );
}
