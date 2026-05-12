export type TemplateLifecycleStatus = "draft" | "active" | "archived";

export type ActiveTemplateSummary = {
  templateId: string;
  templateVersion: number;
  name: string;
  description: string;
  lifecycleStatus: TemplateLifecycleStatus;
};

export type TemplateFieldPreview = {
  key: string;
  label: string;
  type: string;
  required: boolean;
};

export type TemplateStatusPreview = {
  value: string;
  label: string;
};

export type TemplateDetail = {
  templateId: string;
  name: string;
  description: string;
  lifecycleStatus: TemplateLifecycleStatus;
  fields: TemplateFieldPreview[];
  statuses: TemplateStatusPreview[];
};
