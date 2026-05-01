import type { FormEvent } from "react";
import type { CreateApplicationInput, JobSearchTemplateField } from "../types/job-search";
import { inputStyle, primaryButtonStyle } from "../utils/presentation";

type ApplicationFormProps = {
  form: CreateApplicationInput;
  isSubmitting: boolean;
  isSuccess: boolean;
  errorMessage?: string;
  templateFields?: JobSearchTemplateField[];
  onChange: (field: keyof CreateApplicationInput, value: string) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
};

export function ApplicationForm({
  form,
  isSubmitting,
  isSuccess,
  errorMessage,
  templateFields = [],
  onChange,
  onSubmit,
}: ApplicationFormProps) {
  // Sprint 5 reads labels from template metadata without turning the MVP into a form builder yet.
  const labelFor = (key: keyof CreateApplicationInput, fallback: string) =>
    templateFields.find((field) => field.key === key)?.label ?? fallback;

  return (
    <section
      style={{
        border: "1px solid #d1d5db",
        borderRadius: 16,
        padding: "1.25rem",
        backgroundColor: "#f8fafc",
        marginBottom: "1.5rem",
      }}
    >
      <h2 style={{ marginTop: 0, fontSize: "1.15rem" }}>Create Application</h2>
      <form
        onSubmit={onSubmit}
        style={{
          display: "grid",
          gap: "0.9rem",
        }}
      >
        <label style={{ display: "grid", gap: "0.35rem" }}>
          <span>{labelFor("company", "Company")}</span>
          <input
            required
            value={form.company}
            onChange={(event) => onChange("company", event.target.value)}
            style={inputStyle}
          />
        </label>

        <label style={{ display: "grid", gap: "0.35rem" }}>
          <span>{labelFor("role", "Role")}</span>
          <input
            required
            value={form.role}
            onChange={(event) => onChange("role", event.target.value)}
            style={inputStyle}
          />
        </label>

        <label style={{ display: "grid", gap: "0.35rem" }}>
          <span>{labelFor("jobLink", "Job Link")}</span>
          <input
            value={form.jobLink}
            onChange={(event) => onChange("jobLink", event.target.value)}
            style={inputStyle}
          />
        </label>

        <label style={{ display: "grid", gap: "0.35rem" }}>
          <span>{labelFor("notes", "Notes")}</span>
          <textarea
            value={form.notes}
            onChange={(event) => onChange("notes", event.target.value)}
            rows={4}
            style={{ ...inputStyle, resize: "vertical" }}
            placeholder="Optional notes for the first application snapshot"
          />
        </label>

        <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
          <button
            type="submit"
            disabled={isSubmitting}
            style={{
              ...primaryButtonStyle,
              padding: "0.8rem 1.15rem",
              cursor: isSubmitting ? "wait" : "pointer",
            }}
          >
            {isSubmitting ? "Creating..." : "Create Application"}
          </button>

          {errorMessage ? <span style={{ color: "#b91c1c" }}>{errorMessage}</span> : null}

          {isSuccess ? (
            <span style={{ color: "#0f766e" }}>Application created and list refreshed.</span>
          ) : null}
        </div>
      </form>
    </section>
  );
}
