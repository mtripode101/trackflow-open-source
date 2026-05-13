import type { TemplateValidationResult } from "../types/template-admin";

export function TemplateValidationSummary({
  validation,
  successMessage,
}: {
  validation: TemplateValidationResult | null;
  successMessage?: string;
}) {
  if (validation?.valid) {
    return (
      <div
        style={{
          borderRadius: 14,
          border: "1px solid #99f6e4",
          backgroundColor: "#ecfeff",
          color: "#0f766e",
          padding: "0.85rem 1rem",
        }}
      >
        {successMessage ?? "Template validation passed."}
      </div>
    );
  }

  if (validation && validation.errors.length > 0) {
    return (
      <div
        style={{
          borderRadius: 14,
          border: "1px solid #fecaca",
          backgroundColor: "#fef2f2",
          color: "#991b1b",
          padding: "0.9rem 1rem",
          display: "grid",
          gap: "0.45rem",
        }}
      >
        <strong>Validation issues</strong>
        <ul style={{ margin: 0, paddingLeft: "1.1rem" }}>
          {validation.errors.map((error, index) => (
            <li key={`${error.code}-${error.field}-${index}`}>
              {error.field ? `${error.field}: ` : ""}
              {error.message}
            </li>
          ))}
        </ul>
      </div>
    );
  }

  return null;
}
