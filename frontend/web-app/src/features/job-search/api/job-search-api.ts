import type {
  ApiErrorPayload,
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

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8095";

/**
 * Reads the BFF response and upgrades raw HTTP failures into clearer UI messages.
 * Sprint 3 uses this helper to keep the product-facing frontend feedback consistent.
 */
async function readJson<T>(response: Response, fallbackMessage: string): Promise<T> {
  if (response.ok) {
    return response.json() as Promise<T>;
  }

  throw new Error(await extractApiErrorMessage(response, fallbackMessage));
}

async function extractApiErrorMessage(response: Response, fallbackMessage: string): Promise<string> {
  const contentType = response.headers.get("content-type") ?? "";

  if (contentType.includes("application/json")) {
    const payload = (await response.json()) as ApiErrorPayload;

    if (payload.fieldErrors && payload.fieldErrors.length > 0) {
      return payload.fieldErrors.map((fieldError) => `${fieldError.field}: ${fieldError.message}`).join(" | ");
    }

    return payload.message ?? payload.error ?? fallbackMessage;
  }

  const text = await response.text();
  return text || fallbackMessage;
}

export async function fetchApplications(): Promise<ApplicationItem[]> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/applications`);
  return readJson<ApplicationItem[]>(response, "Could not load applications.");
}

export async function fetchStatusOptions(): Promise<JobSearchStatusOption[]> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/status-options`);
  return readJson<JobSearchStatusOption[]>(response, "Could not load status options.");
}

export async function fetchJobSearchTemplate(): Promise<JobSearchTemplate> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/template`);
  return readJson<JobSearchTemplate>(response, "Could not load the Job Search template.");
}

export async function createApplication(input: CreateApplicationInput): Promise<ApplicationItem> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/applications`, {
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
  const response = await fetch(
    `${apiBaseUrl}/api/v1/job-search/applications/${input.applicationId}/status-changes`,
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
  const response = await fetch(
    `${apiBaseUrl}/api/v1/job-search/applications/${input.applicationId}/notes`,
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
  const response = await fetch(
    `${apiBaseUrl}/api/v1/job-search/applications/${applicationId}/timeline`,
  );

  return readJson<ApplicationTimelineEntry[]>(response, "Could not load the timeline.");
}
