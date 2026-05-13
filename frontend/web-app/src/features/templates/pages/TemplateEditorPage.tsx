import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ChangeEvent, useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { isApiErrorWithStatus } from "../../../shared/api/http-client";
import { fetchTemplateDetail } from "../api/templates-api";
import {
  createTemplateDraft,
  fetchTemplateDraft,
  publishTemplateDraft,
  updateTemplateDraft,
  validateTemplateDraft,
} from "../api/templates-admin-api";
import { TemplateFieldsTable } from "../components/TemplateFieldsTable";
import { TemplateLifecycleBadge } from "../components/TemplateLifecycleBadge";
import { TemplateStatusesTable } from "../components/TemplateStatusesTable";
import { TemplateValidationSummary } from "../components/TemplateValidationSummary";
import type {
  TemplateDraft,
  TemplateDraftField,
  TemplateDraftInput,
  TemplateDraftStatus,
  TemplatePublicationResult,
  TemplateValidationResult,
} from "../types/template-admin";
import type { TemplateDetail } from "../types/template-catalog";

const FIELD_TYPE_OPTIONS = ["text", "textarea", "url", "date", "number", "select"] as const;

const pageWidthStyle = {
  maxWidth: 1040,
  margin: "0 auto",
  padding: "2rem",
  fontFamily: "system-ui",
} as const;

const panelStyle = {
  borderRadius: 18,
  border: "1px solid #dbeafe",
  backgroundColor: "#ffffff",
  padding: "1rem 1.1rem",
  boxShadow: "0 16px 40px -32px rgba(15, 23, 42, 0.45)",
} as const;

type EditorQueryState =
  | { kind: "draft"; template: TemplateDraft }
  | { kind: "readonly"; template: TemplateDetail };

export function TemplateEditorPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { templateId } = useParams<{ templateId: string }>();
  const isCreateMode = !templateId;

  const [draftInput, setDraftInput] = useState<TemplateDraftInput>(createBlankDraftInput());
  const [validationResult, setValidationResult] = useState<TemplateValidationResult | null>(null);
  const [saveMessage, setSaveMessage] = useState<string | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [publishedTemplate, setPublishedTemplate] = useState<TemplateDraft | null>(null);

  const editorQuery = useQuery({
    queryKey: ["templates", "editor", templateId],
    enabled: Boolean(templateId),
    queryFn: async (): Promise<EditorQueryState> => {
      const currentTemplateId = templateId ?? "";

      try {
        const draft = await fetchTemplateDraft(currentTemplateId);
        return { kind: "draft", template: draft };
      } catch (error) {
        if (!isApiErrorWithStatus(error, 404)) {
          throw error;
        }

        try {
          const template = await fetchTemplateDetail(currentTemplateId);
          return { kind: "readonly", template };
        } catch (detailError) {
          throw isApiErrorWithStatus(detailError, 404)
            ? new Error("Template not found.")
            : detailError;
        }
      }
    },
  });

  useEffect(() => {
    if (editorQuery.data?.kind === "draft") {
      setDraftInput(toDraftInput(editorQuery.data.template));
      setPublishedTemplate(null);
      setSaveMessage(null);
      setStatusMessage(null);
      setValidationResult(null);
    }
  }, [editorQuery.data]);

  const createDraftMutation = useMutation({
    mutationFn: createTemplateDraft,
    onSuccess: async (draft) => {
      setSaveMessage("Draft created.");
      setStatusMessage(null);
      setValidationResult(null);
      await queryClient.invalidateQueries({ queryKey: ["templates", "active"] });
      navigate(`/app/templates/${draft.templateId}/edit`, { replace: true });
    },
  });

  const updateDraftMutation = useMutation({
    mutationFn: (input: TemplateDraftInput) => updateTemplateDraft(templateId ?? "", input),
    onSuccess: (draft) => {
      setDraftInput(toDraftInput(draft));
      setSaveMessage("Draft saved.");
      setStatusMessage(null);
      setValidationResult(null);
    },
  });

  const validateDraftMutation = useMutation({
    mutationFn: () => validateTemplateDraft(templateId ?? ""),
    onSuccess: (validation) => {
      setSaveMessage(null);
      setValidationResult(validation);
      setStatusMessage(validation.valid ? "Draft is ready to publish." : null);
    },
  });

  const publishDraftMutation = useMutation({
    mutationFn: () => publishTemplateDraft(templateId ?? ""),
    onSuccess: async (response: TemplatePublicationResult) => {
      setSaveMessage(null);
      setValidationResult(response.validation);

      if (response.published && response.template) {
        setPublishedTemplate(response.template);
        setStatusMessage("Template published. It is now active and read-only.");
        await queryClient.invalidateQueries({ queryKey: ["templates", "active"] });
      } else {
        setStatusMessage(null);
      }
    },
  });

  const readOnlyTemplate = useMemo(() => {
    if (publishedTemplate) {
      return publishedTemplate;
    }

    if (editorQuery.data?.kind === "readonly") {
      return editorQuery.data.template;
    }

    return null;
  }, [editorQuery.data, publishedTemplate]);

  const isDraftEditable = isCreateMode || (editorQuery.data?.kind === "draft" && !publishedTemplate);

  function updateDraftField<K extends keyof TemplateDraftInput>(key: K, value: TemplateDraftInput[K]) {
    setDraftInput((current) => ({ ...current, [key]: value }));
    setValidationResult(null);
    setSaveMessage(null);
    setStatusMessage(null);
  }

  function updateFieldRow(index: number, key: keyof TemplateDraftField, value: string | boolean | number) {
    updateDraftField(
      "fields",
      draftInput.fields.map((field, currentIndex) =>
        currentIndex === index ? { ...field, [key]: value } : field,
      ),
    );
  }

  function updateStatusRow(index: number, key: keyof TemplateDraftStatus, value: string | number) {
    updateDraftField(
      "statuses",
      draftInput.statuses.map((status, currentIndex) =>
        currentIndex === index ? { ...status, [key]: value } : status,
      ),
    );
  }

  function addField() {
    updateDraftField("fields", [...draftInput.fields, createBlankField(draftInput.fields.length + 1)]);
  }

  function removeField(index: number) {
    updateDraftField(
      "fields",
      draftInput.fields.filter((_, currentIndex) => currentIndex !== index),
    );
  }

  function addStatus() {
    updateDraftField("statuses", [...draftInput.statuses, createBlankStatus(draftInput.statuses.length + 1)]);
  }

  function removeStatus(index: number) {
    updateDraftField(
      "statuses",
      draftInput.statuses.filter((_, currentIndex) => currentIndex !== index),
    );
  }

  function handleSubmit() {
    if (isCreateMode) {
      createDraftMutation.mutate(draftInput);
      return;
    }

    updateDraftMutation.mutate(draftInput);
  }

  const isSaving = createDraftMutation.isPending || updateDraftMutation.isPending;
  const isValidating = validateDraftMutation.isPending;
  const isPublishing = publishDraftMutation.isPending;
  const editorError =
    (createDraftMutation.error as Error | undefined)?.message ??
    (updateDraftMutation.error as Error | undefined)?.message ??
    (validateDraftMutation.error as Error | undefined)?.message ??
    (publishDraftMutation.error as Error | undefined)?.message;

  return (
    <main style={pageWidthStyle}>
      <div style={{ marginBottom: "1.25rem" }}>
        <Link to="/app/templates" style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}>
          {"<-"} Back to templates
        </Link>
      </div>

      {editorQuery.isLoading ? <div style={panelStyle}>Loading template editor...</div> : null}

      {editorQuery.isError ? (
        <div style={{ ...panelStyle, color: "#b91c1c", display: "grid", gap: "0.45rem" }}>
          <strong>Template editor unavailable.</strong>
          <span>{(editorQuery.error as Error).message}</span>
        </div>
      ) : null}

      {!isCreateMode && readOnlyTemplate ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.75rem" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
              <h1 style={{ margin: 0, fontSize: "1.9rem", color: "#0f172a" }}>{readOnlyTemplate.name}</h1>
              <TemplateLifecycleBadge lifecycleStatus={readOnlyTemplate.lifecycleStatus} />
            </div>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>{readOnlyTemplate.description}</p>
            <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
              {publishedTemplate
                ? "This template was just published and is now read-only."
                : "This template is not editable from the current lifecycle state."}
            </span>
          </header>

          {statusMessage ? (
            <SuccessMessage>{statusMessage}</SuccessMessage>
          ) : null}

          {validationResult ? (
            <TemplateValidationSummary validation={validationResult} />
          ) : null}

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.8rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Fields</h2>
            </div>
            <TemplateFieldsTable
              fields={toPreviewFields(readOnlyTemplate.fields)}
            />
          </section>

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.8rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Statuses</h2>
            </div>
            <TemplateStatusesTable
              statuses={toPreviewStatuses(readOnlyTemplate.statuses)}
            />
          </section>
        </div>
      ) : null}

      {(isCreateMode || isDraftEditable) && !readOnlyTemplate ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.75rem" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
              <h1 style={{ margin: 0, fontSize: "1.9rem", color: "#0f172a" }}>
                {isCreateMode ? "New Draft Template" : `Edit Draft: ${draftInput.name || draftInput.templateId}`}
              </h1>
              {!isCreateMode ? <TemplateLifecycleBadge lifecycleStatus="draft" /> : null}
            </div>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>
              {isCreateMode
                ? "Create a draft template with the minimum metadata you need, then validate and publish it later."
                : "Edit this draft template, validate the metadata with backend rules, and publish when it is ready."}
            </p>
          </header>

          {editorError ? (
            <div style={{ ...panelStyle, color: "#b91c1c" }}>{editorError}</div>
          ) : null}

          {saveMessage ? (
            <SuccessMessage>{saveMessage}</SuccessMessage>
          ) : null}

          {statusMessage ? (
            <SuccessMessage>{statusMessage}</SuccessMessage>
          ) : null}

          {validationResult ? (
            <TemplateValidationSummary validation={validationResult} />
          ) : null}

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.85rem" }}>
              <label style={{ display: "grid", gap: "0.35rem" }}>
                <span style={labelStyle}>Template ID</span>
                <input
                  value={draftInput.templateId}
                  disabled={!isCreateMode}
                  onChange={(event) => updateDraftField("templateId", event.target.value)}
                  style={inputStyle}
                />
              </label>

              <label style={{ display: "grid", gap: "0.35rem" }}>
                <span style={labelStyle}>Name</span>
                <input
                  value={draftInput.name}
                  onChange={(event) => updateDraftField("name", event.target.value)}
                  style={inputStyle}
                />
              </label>

              <label style={{ display: "grid", gap: "0.35rem" }}>
                <span style={labelStyle}>Description</span>
                <textarea
                  value={draftInput.description}
                  onChange={(event) => updateDraftField("description", event.target.value)}
                  style={{ ...inputStyle, minHeight: 90, resize: "vertical" }}
                />
              </label>

              <div style={{ display: "grid", gap: "0.85rem", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))" }}>
                <label style={{ display: "grid", gap: "0.35rem" }}>
                  <span style={labelStyle}>Record type</span>
                  <input
                    value={draftInput.recordType}
                    onChange={(event) => updateDraftField("recordType", event.target.value)}
                    style={inputStyle}
                  />
                </label>

                <label style={{ display: "grid", gap: "0.35rem" }}>
                  <span style={labelStyle}>Initial status</span>
                  <input
                    value={draftInput.initialStatus}
                    onChange={(event) => updateDraftField("initialStatus", event.target.value)}
                    style={inputStyle}
                  />
                </label>
              </div>
            </div>
          </section>

          <section style={panelStyle}>
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                gap: "1rem",
                marginBottom: "0.85rem",
                flexWrap: "wrap",
              }}
            >
              <div style={{ display: "grid", gap: "0.2rem" }}>
                <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Fields</h2>
                <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                  Add or adjust the template field metadata for this draft.
                </span>
              </div>
              <button type="button" onClick={addField} style={secondaryButtonStyle}>
                Add field
              </button>
            </div>

            <div style={{ display: "grid", gap: "0.85rem" }}>
              {draftInput.fields.map((field, index) => (
                <div key={`field-${index}`} style={itemEditorStyle}>
                  <div style={gridStyle}>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Field key</span>
                      <input
                        value={field.fieldKey}
                        onChange={(event) => updateFieldRow(index, "fieldKey", event.target.value)}
                        style={inputStyle}
                      />
                    </label>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Label</span>
                      <input
                        value={field.label}
                        onChange={(event) => updateFieldRow(index, "label", event.target.value)}
                        style={inputStyle}
                      />
                    </label>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Field type</span>
                      <select
                        value={field.fieldType}
                        onChange={(event) => updateFieldRow(index, "fieldType", event.target.value)}
                        style={inputStyle}
                      >
                        {FIELD_TYPE_OPTIONS.map((option) => (
                          <option key={option} value={option}>
                            {option}
                          </option>
                        ))}
                      </select>
                    </label>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Display order</span>
                      <input
                        type="number"
                        value={field.displayOrder}
                        onChange={(event) => updateFieldRow(index, "displayOrder", parseIntValue(event))}
                        style={inputStyle}
                      />
                    </label>
                  </div>

                  <div
                    style={{
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "space-between",
                      gap: "1rem",
                      flexWrap: "wrap",
                    }}
                  >
                    <label style={{ display: "inline-flex", alignItems: "center", gap: "0.45rem", color: "#475569" }}>
                      <input
                        type="checkbox"
                        checked={field.required}
                        onChange={(event) => updateFieldRow(index, "required", event.target.checked)}
                      />
                      Required field
                    </label>
                    <button type="button" onClick={() => removeField(index)} style={dangerButtonStyle}>
                      Remove field
                    </button>
                  </div>
                </div>
              ))}

              {draftInput.fields.length === 0 ? (
                <div style={{ color: "#64748b", fontSize: "0.95rem" }}>No fields yet.</div>
              ) : null}
            </div>
          </section>

          <section style={panelStyle}>
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                gap: "1rem",
                marginBottom: "0.85rem",
                flexWrap: "wrap",
              }}
            >
              <div style={{ display: "grid", gap: "0.2rem" }}>
                <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Statuses</h2>
                <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                  Add or adjust the draft status metadata before publishing.
                </span>
              </div>
              <button type="button" onClick={addStatus} style={secondaryButtonStyle}>
                Add status
              </button>
            </div>

            <div style={{ display: "grid", gap: "0.85rem" }}>
              {draftInput.statuses.map((status, index) => (
                <div key={`status-${index}`} style={itemEditorStyle}>
                  <div style={gridStyle}>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Status value</span>
                      <input
                        value={status.statusValue}
                        onChange={(event) => updateStatusRow(index, "statusValue", event.target.value)}
                        style={inputStyle}
                      />
                    </label>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Label</span>
                      <input
                        value={status.label}
                        onChange={(event) => updateStatusRow(index, "label", event.target.value)}
                        style={inputStyle}
                      />
                    </label>
                    <label style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={labelStyle}>Display order</span>
                      <input
                        type="number"
                        value={status.displayOrder}
                        onChange={(event) => updateStatusRow(index, "displayOrder", parseIntValue(event))}
                        style={inputStyle}
                      />
                    </label>
                  </div>

                  <div style={{ display: "flex", justifyContent: "flex-end" }}>
                    <button type="button" onClick={() => removeStatus(index)} style={dangerButtonStyle}>
                      Remove status
                    </button>
                  </div>
                </div>
              ))}

              {draftInput.statuses.length === 0 ? (
                <div style={{ color: "#64748b", fontSize: "0.95rem" }}>No statuses yet.</div>
              ) : null}
            </div>
          </section>

          <section style={{ ...panelStyle, display: "flex", gap: "0.85rem", flexWrap: "wrap" }}>
            <button type="button" onClick={handleSubmit} style={primaryButtonStyle} disabled={isSaving}>
              {isCreateMode ? (isSaving ? "Creating..." : "Create draft") : isSaving ? "Saving..." : "Save draft"}
            </button>

            {!isCreateMode ? (
              <>
                <button
                  type="button"
                  onClick={() => validateDraftMutation.mutate()}
                  style={secondaryButtonStyle}
                  disabled={isValidating}
                >
                  {isValidating ? "Validating..." : "Validate draft"}
                </button>
                <button
                  type="button"
                  onClick={() => publishDraftMutation.mutate()}
                  style={publishButtonStyle}
                  disabled={isPublishing}
                >
                  {isPublishing ? "Publishing..." : "Publish draft"}
                </button>
              </>
            ) : null}
          </section>
        </div>
      ) : null}
    </main>
  );
}

function SuccessMessage({ children }: { children: React.ReactNode }) {
  return (
    <div
      role="status"
      style={{
        borderRadius: 14,
        border: "1px solid #99f6e4",
        backgroundColor: "#ecfeff",
        color: "#0f766e",
        padding: "0.85rem 1rem",
        fontWeight: 700,
      }}
    >
      {children}
    </div>
  );
}

function createBlankDraftInput(): TemplateDraftInput {
  return {
    templateId: "",
    name: "",
    description: "",
    recordType: "",
    initialStatus: "",
    fields: [],
    statuses: [],
  };
}

function createBlankField(displayOrder: number): TemplateDraftField {
  return {
    fieldKey: "",
    label: "",
    fieldType: "text",
    required: false,
    displayOrder,
  };
}

function createBlankStatus(displayOrder: number): TemplateDraftStatus {
  return {
    statusValue: "",
    label: "",
    displayOrder,
  };
}

function toDraftInput(draft: TemplateDraft): TemplateDraftInput {
  return {
    templateId: draft.templateId,
    name: draft.name,
    description: draft.description,
    recordType: draft.recordType,
    initialStatus: draft.initialStatus,
    fields: draft.fields.map((field) => ({ ...field })),
    statuses: draft.statuses.map((status) => ({ ...status })),
  };
}

function toPreviewFields(fields: Array<TemplateDraftField | TemplateDetail["fields"][number]>) {
  return fields.map((field) =>
    "fieldKey" in field
      ? {
          key: field.fieldKey,
          label: field.label,
          type: field.fieldType,
          required: field.required,
        }
      : field,
  );
}

function toPreviewStatuses(statuses: Array<TemplateDraftStatus | TemplateDetail["statuses"][number]>) {
  return statuses.map((status) =>
    "statusValue" in status
      ? {
          value: status.statusValue,
          label: status.label,
        }
      : status,
  );
}

function parseIntValue(event: ChangeEvent<HTMLInputElement>) {
  return Number.parseInt(event.target.value, 10) || 0;
}

const labelStyle = {
  color: "#475569",
  fontSize: "0.92rem",
  fontWeight: 600,
} as const;

const inputStyle = {
  borderRadius: 12,
  border: "1px solid #cbd5e1",
  padding: "0.72rem 0.8rem",
  fontSize: "0.95rem",
  color: "#0f172a",
  backgroundColor: "#ffffff",
} as const;

const gridStyle = {
  display: "grid",
  gap: "0.85rem",
  gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))",
} as const;

const itemEditorStyle = {
  borderRadius: 14,
  border: "1px solid #e2e8f0",
  backgroundColor: "#f8fafc",
  padding: "0.95rem",
  display: "grid",
  gap: "0.85rem",
} as const;

const primaryButtonStyle = {
  borderRadius: 999,
  border: "none",
  padding: "0.7rem 1rem",
  backgroundColor: "#0f766e",
  color: "#ffffff",
  cursor: "pointer",
  fontWeight: 700,
} as const;

const secondaryButtonStyle = {
  borderRadius: 999,
  border: "1px solid #cbd5e1",
  padding: "0.7rem 1rem",
  backgroundColor: "#ffffff",
  color: "#0f172a",
  cursor: "pointer",
  fontWeight: 600,
} as const;

const publishButtonStyle = {
  borderRadius: 999,
  border: "none",
  padding: "0.7rem 1rem",
  backgroundColor: "#1d4ed8",
  color: "#ffffff",
  cursor: "pointer",
  fontWeight: 700,
} as const;

const dangerButtonStyle = {
  borderRadius: 999,
  border: "1px solid #fecaca",
  padding: "0.55rem 0.85rem",
  backgroundColor: "#ffffff",
  color: "#b91c1c",
  cursor: "pointer",
  fontWeight: 600,
} as const;
