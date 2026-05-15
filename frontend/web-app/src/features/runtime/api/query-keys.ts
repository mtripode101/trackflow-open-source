export const runtimeQueryKeys = {
  template: (templateId: string | undefined) => ["runtime", "template", templateId] as const,
  records: (templateId: string | undefined) => ["runtime", "records", templateId] as const,
  record: (templateId: string | undefined, publicId: string | undefined) =>
    ["runtime", "record", templateId, publicId] as const,
  timeline: (templateId: string | undefined, publicId: string | undefined) =>
    ["runtime", "timeline", templateId, publicId] as const,
};
