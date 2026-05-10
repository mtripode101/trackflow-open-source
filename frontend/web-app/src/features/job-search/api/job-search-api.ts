import type {
  ApplicationItem,
  ApplicationNote,
  ApplicationStatusChange,
  ApplicationTimelineEntry,
  ChangeApplicationStatusInput,
  CreateApplicationInput,
  CreateApplicationNoteInput,
  JobSearchStatusOption,
  JobSearchTemplate,
} from "../types/job-search";
import { apiFetch, readJson } from "../../../shared/api/http-client";

export async function fetchApplications(): Promise<ApplicationItem[]> {
  const response = await apiFetch("/api/v1/job-search/applications");
  return readJson<ApplicationItem[]>(response, "Could not load applications.");
}

export async function fetchStatusOptions(): Promise<JobSearchStatusOption[]> {
  const response = await apiFetch("/api/v1/job-search/status-options");
  return readJson<JobSearchStatusOption[]>(response, "Could not load status options.");
}

export async function fetchJobSearchTemplate(): Promise<JobSearchTemplate> {
  const response = await apiFetch("/api/v1/job-search/template");
  return readJson<JobSearchTemplate>(response, "Could not load the Job Search template.");
}

export async function createApplication(input: CreateApplicationInput): Promise<ApplicationItem> {
  const response = await apiFetch("/api/v1/job-search/applications", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(input),
  });

  return readJson<ApplicationItem>(response, "Could not create the application.");
}

export async function changeApplicationStatus(
  input: ChangeApplicationStatusInput,
): Promise<ApplicationStatusChange> {
  const response = await apiFetch(
    `/api/v1/job-search/applications/${input.applicationId}/status-changes`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ targetStatus: input.targetStatus }),
    },
  );

  return readJson<ApplicationStatusChange>(response, "Could not change the application status.");
}

export async function createApplicationNote(
  input: CreateApplicationNoteInput,
): Promise<ApplicationNote> {
  const response = await apiFetch(
    `/api/v1/job-search/applications/${input.applicationId}/notes`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ text: input.text }),
    },
  );

  return readJson<ApplicationNote>(response, "Could not add the note.");
}

export async function fetchApplicationTimeline(
  applicationId: string,
): Promise<ApplicationTimelineEntry[]> {
  const response = await apiFetch(`/api/v1/job-search/applications/${applicationId}/timeline`);

  return readJson<ApplicationTimelineEntry[]>(response, "Could not load the timeline.");
}
