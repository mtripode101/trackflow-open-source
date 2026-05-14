export const runtimeQueryKeys = {
  template: (templateId: string | undefined) => ["runtime", "template", templateId] as const,
};
