import type { TemplateLifecycleStatus } from "./template-catalog";

export type TemplateDraftField = {
  fieldKey: string;
  label: string;
  fieldType: string;
  required: boolean;
  displayOrder: number;
  options?: TemplateDraftFieldOption[];
};

export type TemplateDraftFieldOption = {
  value: string;
  label: string;
  displayOrder: number;
};

export type TemplateDraftStatus = {
  statusValue: string;
  label: string;
  displayOrder: number;
};

export type TemplateDraft = {
  templateId: string;
  templateVersion: number;
  lifecycleStatus: TemplateLifecycleStatus;
  name: string;
  description: string;
  recordType: string;
  initialStatus: string;
  fields: TemplateDraftField[];
  statuses: TemplateDraftStatus[];
};

export type TemplateDraftInput = {
  templateId: string;
  name: string;
  description: string;
  recordType: string;
  initialStatus: string;
  fields: TemplateDraftField[];
  statuses: TemplateDraftStatus[];
};

export type TemplateValidationError = {
  code: string;
  field: string;
  message: string;
};

export type TemplateValidationResult = {
  valid: boolean;
  errors: TemplateValidationError[];
};

export type TemplatePublicationResult = {
  published: boolean;
  validation: TemplateValidationResult;
  template: TemplateDraft | null;
};
