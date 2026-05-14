export const runtimeQueryKeys = {
  template: (templateId: string | undefined) => ["runtime", "template", templateId] as const,
  records: (templateId: string | undefined) => ["runtime", "records", templateId] as const,
};
