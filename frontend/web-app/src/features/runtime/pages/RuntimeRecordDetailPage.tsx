import { FormEvent, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { TemplateLifecycleBadge } from "../../templates/components/TemplateLifecycleBadge";
import type { TemplateFieldPreview } from "../../templates/types/template-catalog";
import {
  addRuntimeNote,
  changeRuntimeRecordStatus,
  fetchRuntimeRecord,
  fetchRuntimeTimeline,
  updateRuntimeRecord,
} from "../api/runtime-api";
import { runtimeQueryKeys } from "../api/query-keys";
import { ApiError } from "../../../shared/api/http-client";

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

export function RuntimeRecordDetailPage() {
  const { templateId, publicId } = useParams<{ templateId: string; publicId: string }>();
  const queryClient = useQueryClient();
  const [statusDraft, setStatusDraft] = useState("");
  const [noteDraft, setNoteDraft] = useState("");
  const [isEditing, setIsEditing] = useState(false);
  const [editValues, setEditValues] = useState<Record<string, string>>({});

  const templateQuery = useQuery({
    queryKey: runtimeQueryKeys.template(templateId),
    queryFn: () => fetchTemplateDetail(templateId ?? ""),
    enabled: Boolean(templateId),
    retry: false,
  });

  const recordQuery = useQuery({
    queryKey: runtimeQueryKeys.record(templateId, publicId),
    queryFn: () => fetchRuntimeRecord(templateId ?? "", publicId ?? ""),
    enabled:
      Boolean(templateId) &&
      Boolean(publicId) &&
      templateQuery.isSuccess &&
      templateQuery.data.lifecycleStatus === "active",
    retry: false,
  });

  const changeStatusMutation = useMutation({
    mutationFn: changeRuntimeRecordStatus,
    onSuccess: async (record) => {
      setStatusDraft(record.status);
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.record(templateId, publicId) });
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.records(templateId) });
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.timeline(templateId, publicId) });
    },
  });

  const timelineQuery = useQuery({
    queryKey: runtimeQueryKeys.timeline(templateId, publicId),
    queryFn: () => fetchRuntimeTimeline(templateId ?? "", publicId ?? ""),
    enabled:
      Boolean(templateId) &&
      Boolean(publicId) &&
      templateQuery.isSuccess &&
      templateQuery.data.lifecycleStatus === "active" &&
      recordQuery.isSuccess,
    retry: false,
  });

  const addNoteMutation = useMutation({
    mutationFn: addRuntimeNote,
    onSuccess: async () => {
      setNoteDraft("");
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.timeline(templateId, publicId) });
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.record(templateId, publicId) });
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.records(templateId) });
    },
  });

  const updateRecordMutation = useMutation({
    mutationFn: updateRuntimeRecord,
    onSuccess: async (record) => {
      setIsEditing(false);
      setEditValues(record.fieldValues);
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.record(templateId, publicId) });
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.records(templateId) });
      await queryClient.invalidateQueries({ queryKey: runtimeQueryKeys.timeline(templateId, publicId) });
    },
  });

  useEffect(() => {
    if (recordQuery.data?.status) {
      setStatusDraft(recordQuery.data.status);
    }
  }, [recordQuery.data?.status]);

  useEffect(() => {
    if (recordQuery.data?.fieldValues && !isEditing) {
      setEditValues(recordQuery.data.fieldValues);
    }
  }, [isEditing, recordQuery.data?.fieldValues]);

  const unavailableMessage = templateQuery.isError
    ? (templateQuery.error as Error).message
    : templateQuery.isSuccess && templateQuery.data.lifecycleStatus !== "active"
      ? "Only active templates can open runtime records."
      : recordQuery.isError
        ? (recordQuery.error as Error).message
        : undefined;

  const orderedFieldEntries =
    templateQuery.isSuccess && recordQuery.isSuccess
      ? [
          ...templateQuery.data.fields
            .filter((field) => Object.prototype.hasOwnProperty.call(recordQuery.data.fieldValues, field.key))
            .map((field) => ({
              key: field.key,
              label: field.label,
              value:
                field.type === "select"
                  ? (field.options ?? []).find((option) => option.value === recordQuery.data.fieldValues[field.key])?.label ??
                    recordQuery.data.fieldValues[field.key]
                  : recordQuery.data.fieldValues[field.key],
            })),
          ...Object.entries(recordQuery.data.fieldValues)
            .filter(([key]) => !templateQuery.data.fields.some((field) => field.key === key))
            .map(([key, value]) => ({
              key,
              label: key,
              value,
            })),
        ]
      : [];

  function handleStatusSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!templateId || !publicId || !statusDraft || statusDraft === recordQuery.data?.status) {
      return;
    }

    changeStatusMutation.mutate({
      templateId,
      publicId,
      status: statusDraft,
    });
  }

  function handleNoteSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!templateId || !publicId || !noteDraft.trim()) {
      return;
    }

    addNoteMutation.mutate({
      templateId,
      publicId,
      note: noteDraft,
    });
  }

  function startEditing() {
    setEditValues(recordQuery.data?.fieldValues ?? {});
    updateRecordMutation.reset();
    setIsEditing(true);
  }

  function cancelEditing() {
    setEditValues(recordQuery.data?.fieldValues ?? {});
    updateRecordMutation.reset();
    setIsEditing(false);
  }

  function handleEditSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!templateId || !publicId) {
      return;
    }

    updateRecordMutation.mutate({
      templateId,
      publicId,
      fieldValues: editValues,
    });
  }

  const editFieldErrors = updateRecordMutation.error instanceof ApiError
    ? updateRecordMutation.error.fieldErrors
    : [];

  return (
    <main style={pageWidthStyle}>
      <div style={{ marginBottom: "1.25rem", display: "flex", gap: "0.9rem", flexWrap: "wrap" }}>
        <Link
          to={templateId ? `/app/runtime/templates/${templateId}` : "/app/templates"}
          style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}
        >
          {"<-"} Back to runtime records
        </Link>
        {templateId ? (
          <Link
            to={`/app/runtime/templates/${templateId}/create`}
            style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}
          >
            Create record
          </Link>
        ) : null}
      </div>

      {templateQuery.isLoading ? <div style={panelStyle}>Loading runtime record...</div> : null}

      {unavailableMessage ? (
        <div style={{ ...panelStyle, color: "#b91c1c", display: "grid", gap: "0.45rem" }}>
          <strong>Runtime record unavailable.</strong>
          <span>{unavailableMessage}</span>
        </div>
      ) : null}

      {templateQuery.isSuccess && recordQuery.isSuccess ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.6rem" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
              <h1 style={{ margin: 0, fontSize: "1.85rem", color: "#0f172a" }}>{recordQuery.data.publicId}</h1>
              <TemplateLifecycleBadge lifecycleStatus={templateQuery.data.lifecycleStatus} />
            </div>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>
              {templateQuery.data.name} runtime record detail.
            </p>
            <dl
              style={{
                margin: 0,
                display: "grid",
                gap: "0.55rem",
                gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))",
              }}
            >
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Template</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>{recordQuery.data.templateId}</dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Record Type</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>{recordQuery.data.recordType}</dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Status</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>{recordQuery.data.status}</dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Created At</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>{formatCreatedAt(recordQuery.data.createdAt)}</dd>
              </div>
            </dl>
          </header>

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.85rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Change status</h2>
              <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                Status options come from the active template metadata.
              </span>
            </div>
            <form
              onSubmit={handleStatusSubmit}
              style={{ display: "flex", alignItems: "end", gap: "0.75rem", flexWrap: "wrap" }}
            >
              <label style={{ display: "grid", gap: "0.35rem", minWidth: 220 }}>
                <span style={{ color: "#475569", fontWeight: 700 }}>Target status</span>
                <select
                  value={statusDraft}
                  onChange={(event) => setStatusDraft(event.target.value)}
                  style={{
                    border: "1px solid #cbd5e1",
                    borderRadius: 10,
                    padding: "0.68rem 0.8rem",
                    font: "inherit",
                    backgroundColor: "#ffffff",
                  }}
                >
                  {templateQuery.data.statuses.map((status) => (
                    <option key={status.value} value={status.value}>
                      {status.label}
                      {status.value === recordQuery.data.status ? " (current)" : ""}
                    </option>
                  ))}
                </select>
              </label>
              <button
                type="submit"
                disabled={
                  changeStatusMutation.isPending ||
                  !statusDraft ||
                  statusDraft === recordQuery.data.status
                }
                style={{
                  border: "1px solid #0f766e",
                  borderRadius: 10,
                  backgroundColor: "#0f766e",
                  color: "#ffffff",
                  padding: "0.72rem 1rem",
                  fontWeight: 700,
                  cursor:
                    changeStatusMutation.isPending || statusDraft === recordQuery.data.status
                      ? "not-allowed"
                      : "pointer",
                  opacity:
                    changeStatusMutation.isPending || statusDraft === recordQuery.data.status
                      ? 0.62
                      : 1,
                }}
              >
                {changeStatusMutation.isPending ? "Updating..." : "Update status"}
              </button>
            </form>
            {changeStatusMutation.isSuccess ? (
              <p style={{ color: "#0f766e", margin: "0.8rem 0 0" }}>
                Status updated to {changeStatusMutation.data.status}.
              </p>
            ) : null}
            {changeStatusMutation.isError ? (
              <p style={{ color: "#b91c1c", margin: "0.8rem 0 0" }}>
                {(changeStatusMutation.error as Error).message}
              </p>
            ) : null}
          </section>

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.85rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Field values</h2>
              <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                Editable runtime values stored for this record. Status changes stay separate.
              </span>
            </div>
            {!isEditing ? (
              <div style={{ display: "grid", gap: "0.85rem" }}>
                {orderedFieldEntries.length === 0 ? (
                  <span style={{ color: "#475569" }}>No field values were stored for this record.</span>
                ) : (
                  <dl style={{ margin: 0, display: "grid", gap: "0.85rem" }}>
                    {orderedFieldEntries.map((entry) => (
                      <div key={entry.key} style={{ borderBottom: "1px solid #e2e8f0", paddingBottom: "0.85rem" }}>
                        <dt style={{ fontWeight: 700, color: "#475569" }}>{entry.label}</dt>
                        <dd style={{ margin: "0.25rem 0 0", color: "#0f172a", whiteSpace: "pre-wrap" }}>
                          {entry.value}
                        </dd>
                      </div>
                    ))}
                  </dl>
                )}
                <button
                  type="button"
                  onClick={startEditing}
                  style={{
                    justifySelf: "start",
                    border: "1px solid #0f766e",
                    borderRadius: 10,
                    backgroundColor: "#0f766e",
                    color: "#ffffff",
                    padding: "0.72rem 1rem",
                    fontWeight: 700,
                  }}
                >
                  Edit fields
                </button>
                {updateRecordMutation.isSuccess ? (
                  <p style={{ color: "#0f766e", margin: 0 }}>Runtime record updated.</p>
                ) : null}
              </div>
            ) : (
              <form onSubmit={handleEditSubmit} style={{ display: "grid", gap: "0.85rem" }}>
                {templateQuery.data.fields.map((field) => {
                  const fieldError = editFieldErrors.find((error) => error.field === field.key);
                  return (
                    <label key={field.key} style={{ display: "grid", gap: "0.35rem" }}>
                      <span style={{ color: "#475569", fontWeight: 700 }}>
                        {field.label}
                        {field.required ? " *" : ""}
                      </span>
                      {renderEditField(
                        field,
                        editValues[field.key] ?? "",
                        (value) => setEditValues((current) => ({ ...current, [field.key]: value })),
                      )}
                      {fieldError ? (
                        <span style={{ color: "#b91c1c", fontSize: "0.9rem" }}>{fieldError.message}</span>
                      ) : null}
                    </label>
                  );
                })}
                {updateRecordMutation.isError ? (
                  <p style={{ color: "#b91c1c", margin: 0 }}>{(updateRecordMutation.error as Error).message}</p>
                ) : null}
                <div style={{ display: "flex", gap: "0.65rem", flexWrap: "wrap" }}>
                  <button
                    type="submit"
                    disabled={updateRecordMutation.isPending}
                    style={{
                      border: "1px solid #0f766e",
                      borderRadius: 10,
                      backgroundColor: "#0f766e",
                      color: "#ffffff",
                      padding: "0.72rem 1rem",
                      fontWeight: 700,
                    }}
                  >
                    {updateRecordMutation.isPending ? "Saving..." : "Save changes"}
                  </button>
                  <button
                    type="button"
                    onClick={cancelEditing}
                    disabled={updateRecordMutation.isPending}
                    style={{
                      border: "1px solid #cbd5e1",
                      borderRadius: 10,
                      backgroundColor: "#ffffff",
                      color: "#0f172a",
                      padding: "0.72rem 1rem",
                      fontWeight: 700,
                    }}
                  >
                    Cancel
                  </button>
                </div>
              </form>
            )}
          </section>

          <section style={panelStyle}>
            <div style={{ display: "grid", gap: "0.2rem", marginBottom: "0.85rem" }}>
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>Activity</h2>
              <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                Runtime record creation, status changes, and notes.
              </span>
            </div>

            <form onSubmit={handleNoteSubmit} style={{ display: "grid", gap: "0.6rem", marginBottom: "1rem" }}>
              <label style={{ display: "grid", gap: "0.35rem" }}>
                <span style={{ color: "#475569", fontWeight: 700 }}>Add note</span>
                <textarea
                  value={noteDraft}
                  onChange={(event) => setNoteDraft(event.target.value)}
                  rows={3}
                  style={{
                    border: "1px solid #cbd5e1",
                    borderRadius: 10,
                    padding: "0.68rem 0.8rem",
                    font: "inherit",
                    resize: "vertical",
                  }}
                />
              </label>
              <button
                type="submit"
                disabled={addNoteMutation.isPending || !noteDraft.trim()}
                style={{
                  justifySelf: "start",
                  border: "1px solid #0f766e",
                  borderRadius: 10,
                  backgroundColor: "#0f766e",
                  color: "#ffffff",
                  padding: "0.72rem 1rem",
                  fontWeight: 700,
                  cursor: addNoteMutation.isPending || !noteDraft.trim() ? "not-allowed" : "pointer",
                  opacity: addNoteMutation.isPending || !noteDraft.trim() ? 0.62 : 1,
                }}
              >
                {addNoteMutation.isPending ? "Adding..." : "Add note"}
              </button>
            </form>

            {addNoteMutation.isSuccess ? (
              <p style={{ color: "#0f766e", margin: "0 0 0.8rem" }}>Note added.</p>
            ) : null}
            {addNoteMutation.isError ? (
              <p style={{ color: "#b91c1c", margin: "0 0 0.8rem" }}>
                {(addNoteMutation.error as Error).message}
              </p>
            ) : null}

            {timelineQuery.isLoading ? <span style={{ color: "#475569" }}>Loading activity...</span> : null}
            {timelineQuery.isError ? (
              <p style={{ color: "#b91c1c", margin: 0 }}>{(timelineQuery.error as Error).message}</p>
            ) : null}
            {timelineQuery.isSuccess && timelineQuery.data.items.length === 0 ? (
              <span style={{ color: "#475569" }}>No activity recorded yet.</span>
            ) : null}
            {timelineQuery.isSuccess && timelineQuery.data.items.length > 0 ? (
              <ol style={{ display: "grid", gap: "0.85rem", paddingLeft: "1.2rem", margin: 0 }}>
                {timelineQuery.data.items.map((item, index) => (
                  <li key={`${item.type}-${item.createdAt}-${index}`} style={{ color: "#0f172a" }}>
                    <div style={{ display: "grid", gap: "0.2rem" }}>
                      <strong>{formatActivityType(item.type)}</strong>
                      <span style={{ color: "#475569" }}>{item.message}</span>
                      <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
                        {formatCreatedAt(item.createdAt)} by {item.actor || "unknown"}
                      </span>
                    </div>
                  </li>
                ))}
              </ol>
            ) : null}
          </section>
        </div>
      ) : null}
    </main>
  );
}

function formatActivityType(type: string) {
  switch (type) {
    case "runtime_record_created":
      return "Record created";
    case "runtime_status_changed":
      return "Status changed";
    case "runtime_note_added":
      return "Note added";
    case "runtime_record_updated":
      return "Record updated";
    default:
      return "Activity";
  }
}

function renderEditField(
  field: TemplateFieldPreview,
  value: string,
  onChange: (value: string) => void,
) {
  const baseStyle = {
    border: "1px solid #cbd5e1",
    borderRadius: 10,
    padding: "0.68rem 0.8rem",
    font: "inherit",
    backgroundColor: "#ffffff",
  } as const;

  if (field.type === "textarea") {
    return (
      <textarea
        value={value}
        onChange={(event) => onChange(event.target.value)}
        rows={4}
        style={{ ...baseStyle, resize: "vertical" }}
      />
    );
  }

  if (field.type === "select") {
    return (
      <select value={value} onChange={(event) => onChange(event.target.value)} style={baseStyle}>
        <option value="">Select {field.label}</option>
        {(field.options ?? []).map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
    );
  }

  return (
    <input
      type={field.type === "number" || field.type === "date" || field.type === "url" ? field.type : "text"}
      value={value}
      onChange={(event) => onChange(event.target.value)}
      style={baseStyle}
    />
  );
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
