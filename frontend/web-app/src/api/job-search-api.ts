import type {
  ApplicationItem,
  ApplicationNote,
  ApplicationStatusChange,
  ApplicationTimelineEntry,
  ChangeApplicationStatusInput,
  CreateApplicationInput,
  CreateApplicationNoteInput,
} from "../types/job-search";

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8095";

/**
 * Keeps all BFF calls in one place so UI components stay focused on rendering.
 */
async function readJson<T>(response: Response, fallbackMessage: string): Promise<T> {
  if (!response.ok) {
    throw new Error(fallbackMessage);
  }

  return response.json() as Promise<T>;
}

export async function fetchApplications(): Promise<ApplicationItem[]> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/applications`);
  return readJson<ApplicationItem[]>(response, "Could not load applications.");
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
