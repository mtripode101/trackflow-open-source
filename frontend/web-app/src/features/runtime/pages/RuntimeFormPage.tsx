import { FormEvent, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient, type UseQueryResult } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { ApiError } from "../../../shared/api/http-client";
import { fetchTemplateDetail } from "../../templates/api/templates-api";
import type { TemplateDetail, TemplateFieldPreview } from "../../templates/types/template-catalog";
import { createRuntimeRecord } from "../api/runtime-api";
import { runtimeQueryFilters, runtimeQueryKeys } from "../api/query-keys";
import { DynamicRuntimeForm } from "../components/DynamicRuntimeForm";
import { RuntimeCreateResult } from "../components/RuntimeCreateResult";
import { RuntimeStatePanel } from "../components/RuntimeStatePanel";
import type { RuntimeFieldValue, RuntimeRecordList } from "../types/runtime";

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

export function RuntimeFormPage() {
  const { templateId } = useParams<{ templateId: string }>();
  const queryClient = useQueryClient();
  const [values, setValues] = useState<Record<string, RuntimeFieldValue | "">>({});
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const templateQuery = useQuery({
    queryKey: runtimeQueryKeys.template(templateId),
    queryFn: () => fetchTemplateDetail(templateId ?? ""),
    enabled: Boolean(templateId),
    retry: false,
  });

  const createRecordMutation = useMutation({
    mutationFn: createRuntimeRecord,
    onSuccess: (createdRecord) => {
      setFieldErrors({});
      setValues(initialValuesForFields(templateQuery.data?.fields ?? []));
      queryClient.setQueryData<RuntimeRecordList>(
        runtimeQueryKeys.records(createdRecord.templateId),
        (current) => upsertRuntimeRecordList(current, createdRecord),
      );
      queryClient.setQueryData(runtimeQueryKeys.record(createdRecord.templateId, createdRecord.publicId), createdRecord);
      void queryClient.invalidateQueries(runtimeQueryFilters.records(createdRecord.templateId));
      void queryClient.invalidateQueries(runtimeQueryFilters.record(createdRecord.templateId, createdRecord.publicId));
    },
    onError: (error) => {
      if (error instanceof ApiError && error.fieldErrors.length > 0) {
        setFieldErrors(toFieldErrorMap(error.fieldErrors));
        return;
      }

      setFieldErrors({});
    },
  });

  useEffect(() => {
    if (!templateQuery.data) {
      return;
    }

    setValues((current) => {
      const next = initialValuesForFields(templateQuery.data.fields);

      for (const field of templateQuery.data.fields) {
        next[field.key] = current[field.key] ?? "";
      }

      return next;
    });
  }, [templateQuery.data]);

  function handleChange(fieldKey: string, value: RuntimeFieldValue | "") {
    if (createRecordMutation.isSuccess || createRecordMutation.isError) {
      createRecordMutation.reset();
    }

    setValues((current) => ({ ...current, [fieldKey]: value }));
    setFieldErrors((current) => {
      const next = { ...current };
      delete next[fieldKey];
      return next;
    });
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!templateQuery.data || templateQuery.data.lifecycleStatus !== "active") {
      return;
    }

    const clientErrors = validateRequiredFields(templateQuery.data.fields, values);
    if (Object.keys(clientErrors).length > 0) {
      setFieldErrors(clientErrors);
      return;
    }

    createRecordMutation.mutate({
      templateId: templateQuery.data.templateId,
      fieldValues: compactValues(values),
    });
  }

  const unavailableMessage = unavailableTemplateMessage(templateQuery);

  return (
    <main style={pageWidthStyle}>
      <div style={{ marginBottom: "1.25rem" }}>
        <Link
          to={templateId ? `/app/runtime/templates/${templateId}` : "/app/templates"}
          style={{ color: "#0f766e", textDecoration: "none", fontWeight: 600 }}
        >
          {"<-"} Back to runtime records
        </Link>
      </div>

      {templateQuery.isLoading ? (
        <RuntimeStatePanel title="Loading runtime template..." variant="loading">
          Preparing the active template fields for runtime creation.
        </RuntimeStatePanel>
      ) : null}

      {unavailableMessage ? (
        <RuntimeStatePanel title="Runtime form unavailable." variant="error">
          {unavailableMessage}
        </RuntimeStatePanel>
      ) : null}

      {templateQuery.isSuccess && templateQuery.data.lifecycleStatus === "active" ? (
        <div style={{ display: "grid", gap: "1.25rem" }}>
          <header style={{ ...panelStyle, display: "grid", gap: "0.55rem" }}>
            <p
              style={{
                margin: 0,
                fontSize: "0.82rem",
                fontWeight: 700,
                letterSpacing: "0.08em",
                textTransform: "uppercase",
                color: "#0f766e",
              }}
            >
              Runtime Create
            </p>
            <h1 style={{ margin: 0, fontSize: "1.8rem", color: "#0f172a" }}>
              {templateQuery.data.name}
            </h1>
            <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>
              {templateQuery.data.description}
            </p>
            <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
              Template ID: {templateQuery.data.templateId}
            </span>
          </header>

          <DynamicRuntimeForm
            fields={templateQuery.data.fields}
            values={values}
            fieldErrors={fieldErrors}
            isSubmitting={createRecordMutation.isPending}
            onChange={handleChange}
            onSubmit={handleSubmit}
          />

          {createRecordMutation.isError && Object.keys(fieldErrors).length === 0 ? (
            <RuntimeStatePanel title="Runtime record was not created." variant="error">
              {(createRecordMutation.error as Error).message}
            </RuntimeStatePanel>
          ) : null}

          {createRecordMutation.isSuccess ? (
            <RuntimeCreateResult
              record={createRecordMutation.data}
              listPath={`/app/runtime/templates/${templateQuery.data.templateId}`}
            />
          ) : null}
        </div>
      ) : null}
    </main>
  );
}

function validateRequiredFields(
  fields: TemplateFieldPreview[],
  values: Record<string, RuntimeFieldValue | "">,
) {
  return fields.reduce<Record<string, string>>((errors, field) => {
    const value = values[field.key];
    if (field.required && (value === undefined || String(value).trim() === "")) {
      errors[field.key] = `${field.label} is required.`;
      return errors;
    }

    if (field.type === "select" && value !== undefined && String(value).trim() !== "" && (field.options?.length ?? 0) === 0) {
      errors[field.key] = "Select options are not configured for this field yet.";
    }

    return errors;
  }, {});
}

function toFieldErrorMap(fieldErrors: Array<{ field: string; message: string }>) {
  return fieldErrors.reduce<Record<string, string>>((errors, fieldError) => {
    errors[fieldError.field] = fieldError.message;
    return errors;
  }, {});
}

function compactValues(values: Record<string, RuntimeFieldValue | "">) {
  return Object.fromEntries(
    Object.entries(values).filter(([, value]) => value !== "" && value !== undefined),
  ) as Record<string, RuntimeFieldValue>;
}

function unavailableTemplateMessage(templateQuery: UseQueryResult<TemplateDetail, Error>) {
  if (templateQuery.isError) {
    return (templateQuery.error as Error).message;
  }

  if (templateQuery.isSuccess && templateQuery.data.lifecycleStatus !== "active") {
    return "Only active templates can create runtime records.";
  }

  return undefined;
}


function initialValuesForFields(fields: TemplateFieldPreview[]) {
  return fields.reduce<Record<string, RuntimeFieldValue | "">>((next, field) => {
    next[field.key] = "";
    return next;
  }, {});
}

function upsertRuntimeRecordList(
  current: RuntimeRecordList | undefined,
  createdRecord: RuntimeRecordList["records"][number],
): RuntimeRecordList {
  const records = current?.records ?? [];
  const withoutDuplicate = records.filter((record) => record.publicId !== createdRecord.publicId);
  return { records: [createdRecord, ...withoutDuplicate] };
}
