export const runtimeQueryKeys = {
  root: ["runtime"] as const,
  template: (templateId: string | undefined) => ["runtime", "template", templateId] as const,
  records: (templateId: string | undefined) => ["runtime", "records", templateId] as const,
  record: (templateId: string | undefined, publicId: string | undefined) =>
    ["runtime", "record", templateId, publicId] as const,
  timeline: (templateId: string | undefined, publicId: string | undefined) =>
    ["runtime", "timeline", templateId, publicId] as const,
};

export const runtimeQueryFilters = {
  all: () => ({ queryKey: runtimeQueryKeys.root }),
  template: (templateId: string | undefined) => ({ queryKey: runtimeQueryKeys.template(templateId) }),
  records: (templateId: string | undefined) => ({ queryKey: runtimeQueryKeys.records(templateId) }),
  record: (templateId: string | undefined, publicId: string | undefined) => ({
    queryKey: runtimeQueryKeys.record(templateId, publicId),
  }),
};
