import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import { TemplateLifecycleBadge } from "../../templates/components/TemplateLifecycleBadge";
import { fetchRuntimeRecord } from "../api/runtime-api";
import { runtimeQueryKeys } from "../api/query-keys";
import {
  RuntimeActivityTimeline,
  type RuntimeActivityEntry,
} from "../components/RuntimeActivityTimeline";
import { RuntimeStatePanel } from "../components/RuntimeStatePanel";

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

const statusBadgeStyle = {
  display: "inline-flex",
  alignItems: "center",
  borderRadius: 999,
  border: "1px solid #cbd5e1",
  backgroundColor: "#f8fafc",
  padding: "0.28rem 0.65rem",
  fontWeight: 700,
  color: "#334155",
} as const;

export function RuntimeRecordDetailPage() {
  const { templateId, publicId } = useParams<{
    templateId: string;
    publicId: string;
  }>();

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
            .filter((field) =>
              Object.prototype.hasOwnProperty.call(
                recordQuery.data.fieldValues,
                field.key,
              ),
            )
            .map((field) => ({
              key: field.key,
              label: field.label,
              value: recordQuery.data.fieldValues[field.key],
            })),
          ...Object.entries(recordQuery.data.fieldValues)
            .filter(
              ([key]) =>
                !templateQuery.data.fields.some((field) => field.key === key),
            )
            .map(([key, value]) => ({
              key,
              label: key,
              value,
            })),
        ]
      : [];

  const activityEntries: RuntimeActivityEntry[] = recordQuery.isSuccess
    ? [
        {
          id: `${recordQuery.data.publicId}-created`,
          type: "runtime_record_created",
          occurredAt: recordQuery.data.createdAt,
          title: "Runtime record created",
          description: `Created ${recordQuery.data.publicId} from the active ${recordQuery.data.templateId} template.`,
        },
      ]
    : [];

  return (
    <main style={pageWidthStyle}>
      <div
        style={{
          marginBottom: "1.25rem",
          display: "flex",
          gap: "0.9rem",
          flexWrap: "wrap",
        }}
      >
        <Link
          to={
            templateId
              ? `/app/runtime/templates/${templateId}`
              : "/app/templates"
          }
          style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}
        >
          {"<-"} Back to runtime records
        </Link>
        {templateId ? (
          <Link
            to={`/app/runtime/templates/${templateId}/create`}
            style={{
              color: "#0f766e",
              textDecoration: "none",
              fontWeight: 600,
            }}
          >
            Create record
          </Link>
        ) : null}
      </div>

      {templateQuery.isLoading ? (
        <RuntimeStatePanel
          title="Loading runtime template..."
          variant="loading"
        >
          Preparing the runtime record detail page.
        </RuntimeStatePanel>
      ) : null}

      {templateQuery.isSuccess && recordQuery.isLoading ? (
        <RuntimeStatePanel title="Loading runtime record..." variant="loading">
          Fetching the latest record fields and status.
        </RuntimeStatePanel>
      ) : null}

      {unavailableMessage ? (
        <RuntimeStatePanel title="Runtime record unavailable." variant="error">
          {unavailableMessage}
        </RuntimeStatePanel>
      ) : null}

      {templateQuery.isSuccess && recordQuery.isSuccess ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.75rem" }}>
            <div
              style={{
                display: "flex",
                alignItems: "center",
                gap: "0.75rem",
                flexWrap: "wrap",
              }}
            >
              <h1 style={{ margin: 0, fontSize: "1.85rem", color: "#0f172a" }}>
                {recordQuery.data.publicId}
              </h1>
              <TemplateLifecycleBadge
                lifecycleStatus={templateQuery.data.lifecycleStatus}
              />
            </div>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>
              {templateQuery.data.name} runtime record detail.
            </p>
            <dl
              style={{
                margin: 0,
                display: "grid",
                gap: "0.75rem",
                gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))",
              }}
            >
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Template</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>
                  {recordQuery.data.templateId}
                </dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>
                  Record Type
                </dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>
                  {recordQuery.data.recordType}
                </dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Owner</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>
                  {formatOwnershipValue(recordQuery.data.ownedBy ?? recordQuery.data.createdBy)}
                </dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Created By</dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>
                  {formatOwnershipValue(recordQuery.data.createdBy)}
                </dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>Status</dt>
                <dd style={{ margin: "0.2rem 0 0" }}>
                  <span style={statusBadgeStyle}>
                    {recordQuery.data.status}
                  </span>
                </dd>
              </div>
              <div>
                <dt style={{ fontWeight: 700, color: "#475569" }}>
                  Created At
                </dt>
                <dd style={{ margin: 0, color: "#0f172a" }}>
                  {formatCreatedAt(recordQuery.data.createdAt)}
                </dd>
              </div>
            </dl>
          </header>

          <section style={panelStyle}>
            <div
              style={{
                display: "grid",
                gap: "0.2rem",
                marginBottom: "0.85rem",
              }}
            >
              <h2 style={{ margin: 0, fontSize: "1.05rem", color: "#0f172a" }}>
                Field values
              </h2>
              <span style={{ color: "#64748b", fontSize: "0.92rem" }}>
                Runtime values stored for this record. Blank values are shown as
                --.
              </span>
            </div>
            {orderedFieldEntries.length === 0 ? (
              <RuntimeStatePanel
                title="No field values stored."
                variant="empty"
              >
                This record exists, but no template field values were saved for
                it.
              </RuntimeStatePanel>
            ) : (
              <dl style={{ margin: 0, display: "grid", gap: "0.85rem" }}>
                {orderedFieldEntries.map((entry) => (
                  <div
                    key={entry.key}
                    style={{
                      borderBottom: "1px solid #e2e8f0",
                      paddingBottom: "0.85rem",
                    }}
                  >
                    <dt style={{ fontWeight: 700, color: "#475569" }}>
                      {entry.label}
                    </dt>
                    <dd
                      style={{
                        margin: "0.25rem 0 0",
                        color: "#0f172a",
                        whiteSpace: "pre-wrap",
                      }}
                    >
                      {formatFieldValue(entry.value)}
                    </dd>
                  </div>
                ))}
              </dl>
            )}
          </section>

          <RuntimeActivityTimeline entries={activityEntries} />
        </div>
      ) : null}
    </main>
  );
}

function formatOwnershipValue(value: string | null | undefined) {
  if (value === undefined || value === null || value.trim() === "") {
    return "Runtime system";
  }

  return value;
}

function formatFieldValue(value: string | undefined) {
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
