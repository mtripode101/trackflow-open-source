export type ApplicationItem = {
  applicationId: string;
  publicId: string;
  title: string;
  company: string;
  role: string;
  status: string | null;
  createdAt: string;
  updatedAt: string;
};

export type CreateApplicationInput = {
  company: string;
  role: string;
  jobLink: string;
  notes: string;
};

export type ChangeApplicationStatusInput = {
  applicationId: string;
  targetStatus: string;
};

export type ApplicationStatusChange = {
  applicationId: string;
  previousStatus: string | null;
  currentStatus: string;
  changedAt: string;
};

export type CreateApplicationNoteInput = {
  applicationId: string;
  text: string;
};

export type ApplicationNote = {
  noteId: string;
  applicationId: string;
  text: string;
  createdAt: string;
};

export type ApplicationTimelineEntry = {
  entryId: string;
  entryType: string;
  source: string;
  occurredAt: string;
  title: string;
  description: string;
};

export type JobSearchStatusOption = {
  value: string;
  label: string;
};

export type JobSearchTemplateField = {
  key: keyof CreateApplicationInput;
  label: string;
  type: "text" | "url" | "textarea";
  required: boolean;
};

export type JobSearchTemplate = {
  templateId: string;
  name: string;
  description: string;
  fields: JobSearchTemplateField[];
  statuses: JobSearchStatusOption[];
};

export type ApiFieldError = {
  field: string;
  message: string;
};

export type ApiErrorPayload = {
  code?: string;
  message?: string;
  error?: string;
  fieldErrors?: ApiFieldError[];
};
