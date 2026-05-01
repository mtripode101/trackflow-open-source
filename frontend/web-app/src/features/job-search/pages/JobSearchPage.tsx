import { FormEvent, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  changeApplicationStatus,
  createApplication,
  createApplicationNote,
  fetchApplications,
  fetchJobSearchTemplate,
} from "../api/job-search-api";
import { jobSearchQueryKeys } from "../api/query-keys";
import { ApplicationCard } from "../components/ApplicationCard";
import { ApplicationForm } from "../components/ApplicationForm";
import type {
  CreateApplicationInput,
  CreateApplicationNoteInput,
} from "../types/job-search";
import { panelStyle } from "../utils/presentation";

export function JobSearchPage() {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<CreateApplicationInput>({
    company: "",
    role: "",
    jobLink: "",
    notes: "",
  });
  const [statusDrafts, setStatusDrafts] = useState<Record<string, string>>({});
  const [lastUpdatedApplicationId, setLastUpdatedApplicationId] = useState<string | null>(null);
  const [lastNotedApplicationId, setLastNotedApplicationId] = useState<string | null>(null);

  // This query owns the full visible list so every write action can refresh the same source of truth.
  const applicationsQuery = useQuery({
    queryKey: jobSearchQueryKeys.applications,
    queryFn: fetchApplications,
  });

  const templateQuery = useQuery({
    queryKey: jobSearchQueryKeys.template,
    queryFn: fetchJobSearchTemplate,
  });

  const createApplicationMutation = useMutation({
    mutationFn: createApplication,
    onSuccess: async () => {
      setForm({
        company: "",
        role: "",
        jobLink: "",
        notes: "",
      });
      await queryClient.invalidateQueries({ queryKey: jobSearchQueryKeys.applications });
    },
  });

  const changeStatusMutation = useMutation({
    mutationFn: changeApplicationStatus,
    onSuccess: async (response) => {
      setLastUpdatedApplicationId(response.applicationId);

      // Invalidating both queries keeps the list and the expanded timeline aligned after a status change.
      await queryClient.invalidateQueries({ queryKey: jobSearchQueryKeys.applications });
      await queryClient.invalidateQueries({
        queryKey: jobSearchQueryKeys.timeline(response.applicationId),
      });
    },
  });

  const createNoteMutation = useMutation({
    mutationFn: createApplicationNote,
    onSuccess: async (response) => {
      setLastNotedApplicationId(response.applicationId);
      await queryClient.invalidateQueries({ queryKey: jobSearchQueryKeys.applications });
      await queryClient.invalidateQueries({
        queryKey: jobSearchQueryKeys.timeline(response.applicationId),
      });
    },
  });

  useEffect(() => {
    if (!applicationsQuery.data) {
      return;
    }

    // Sync the local draft values with the latest list so selects stay stable after refetches.
    setStatusDrafts((current) => {
      const next = { ...current };

      for (const application of applicationsQuery.data) {
        next[application.applicationId] = current[application.applicationId] ?? application.status ?? "";
      }

      return next;
    });
  }, [applicationsQuery.data]);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    createApplicationMutation.mutate(form);
  }

  function handleStatusChange(applicationId: string) {
    const targetStatus = statusDrafts[applicationId];

    if (!targetStatus) {
      return;
    }

    changeStatusMutation.mutate({ applicationId, targetStatus });
  }

  function handleApplicationFormChange(field: keyof CreateApplicationInput, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleNoteSubmit(applicationId: string, text: string) {
    await createNoteMutation.mutateAsync({
      applicationId,
      text,
    } satisfies CreateApplicationNoteInput);
  }

  return (
    <main
      style={{
        fontFamily: "system-ui",
        padding: "2rem",
        maxWidth: 1040,
        margin: "0 auto",
        color: "#1f2937",
      }}
    >
      <header style={{ marginBottom: "2rem" }}>
        <p
          style={{
            margin: 0,
            fontSize: "0.85rem",
            fontWeight: 700,
            letterSpacing: "0.08em",
            textTransform: "uppercase",
            color: "#0f766e",
          }}
        >
          TrackFlow MVP
        </p>
        <h1 style={{ margin: "0.35rem 0 0.75rem", fontSize: "2rem" }}>
          {templateQuery.data?.name ?? "Job Search"} Applications
        </h1>
        <p style={{ margin: 0, lineHeight: 1.6, maxWidth: 760 }}>
          {templateQuery.data?.description ??
            "Create applications, update status, add notes, and scan the timeline without leaving the list."}
        </p>
        <p style={{ margin: "0.65rem 0 0", color: "#64748b", fontSize: "0.9rem" }}>
          Template: {templateQuery.data?.templateId ?? "loading"}
        </p>
      </header>

      <ApplicationForm
        form={form}
        isSubmitting={createApplicationMutation.isPending}
        isSuccess={createApplicationMutation.isSuccess}
        errorMessage={
          createApplicationMutation.isError
            ? (createApplicationMutation.error as Error).message
            : undefined
        }
        templateFields={templateQuery.data?.fields}
        onChange={handleApplicationFormChange}
        onSubmit={handleSubmit}
      />

      <section>
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "1rem",
            marginBottom: "1rem",
          }}
        >
          <div style={{ display: "grid", gap: "0.2rem" }}>
            <h2 style={{ margin: 0, fontSize: "1.15rem" }}>Applications</h2>
            <span style={{ color: "#64748b", fontSize: "0.9rem" }}>
              Status options come from template metadata so the UI stays aligned with MVP product rules.
            </span>
            {templateQuery.isLoading ? (
              <span style={{ color: "#0f766e", fontSize: "0.85rem" }}>
                Loading template metadata...
              </span>
            ) : null}
          </div>

          <button
            type="button"
            onClick={() => applicationsQuery.refetch()}
            disabled={applicationsQuery.isFetching}
            style={{
              border: "1px solid #cbd5e1",
              borderRadius: 10,
              padding: "0.65rem 0.95rem",
              backgroundColor: "#ffffff",
              cursor: applicationsQuery.isFetching ? "wait" : "pointer",
            }}
          >
            {applicationsQuery.isFetching ? "Refreshing..." : "Refresh"}
          </button>
        </div>

        {applicationsQuery.isLoading ? (
          <div style={panelStyle}>Loading applications...</div>
        ) : null}

        {applicationsQuery.isError ? (
          <div style={{ ...panelStyle, color: "#b91c1c" }}>
            {(applicationsQuery.error as Error).message}
          </div>
        ) : null}

        {applicationsQuery.isSuccess && applicationsQuery.data.length === 0 ? (
          <div style={panelStyle}>
            No applications yet. Create the first one from the form above.
          </div>
        ) : null}

        {applicationsQuery.isSuccess && applicationsQuery.data.length > 0 ? (
          <div style={{ display: "grid", gap: "0.9rem" }}>
            {applicationsQuery.data.map((application) => (
              <ApplicationCard
                key={application.applicationId}
                application={application}
                statusDraft={statusDrafts[application.applicationId] ?? application.status ?? ""}
                statusOptions={templateQuery.data?.statuses ?? []}
                isLoadingStatusOptions={templateQuery.isLoading}
                statusOptionsError={
                  templateQuery.isError
                    ? (templateQuery.error as Error).message
                    : undefined
                }
                isUpdatingStatus={
                  changeStatusMutation.isPending &&
                  changeStatusMutation.variables?.applicationId === application.applicationId
                }
                isAddingNote={
                  createNoteMutation.isPending &&
                  createNoteMutation.variables?.applicationId === application.applicationId
                }
                statusErrorMessage={
                  changeStatusMutation.isError &&
                  changeStatusMutation.variables?.applicationId === application.applicationId
                    ? (changeStatusMutation.error as Error).message
                    : undefined
                }
                noteErrorMessage={
                  createNoteMutation.isError &&
                  createNoteMutation.variables?.applicationId === application.applicationId
                    ? (createNoteMutation.error as Error).message
                    : undefined
                }
                noteSuccessMessage={
                  createNoteMutation.isSuccess &&
                  lastNotedApplicationId === application.applicationId
                    ? "Note added and timeline refreshed."
                    : undefined
                }
                onStatusDraftChange={(value) =>
                  setStatusDrafts((current) => ({
                    ...current,
                    [application.applicationId]: value,
                  }))
                }
                onStatusSubmit={() => handleStatusChange(application.applicationId)}
                onNoteSubmit={(text) => handleNoteSubmit(application.applicationId, text)}
              />
            ))}
          </div>
        ) : null}

        {changeStatusMutation.isSuccess && lastUpdatedApplicationId ? (
          <div style={{ ...panelStyle, color: "#0f766e", marginTop: "1rem" }}>
            Status updated to {changeStatusMutation.data.currentStatus}. The application list and
            timeline were refreshed.
          </div>
        ) : null}

        {createNoteMutation.isSuccess && lastNotedApplicationId ? (
          <div style={{ ...panelStyle, color: "#0f766e", marginTop: "1rem" }}>
            Note saved and timeline updated.
          </div>
        ) : null}

        {changeStatusMutation.isError && !changeStatusMutation.variables?.applicationId ? (
          <div style={{ ...panelStyle, color: "#b91c1c", marginTop: "1rem" }}>
            {(changeStatusMutation.error as Error).message}
          </div>
        ) : null}
      </section>
    </main>
  );
}
