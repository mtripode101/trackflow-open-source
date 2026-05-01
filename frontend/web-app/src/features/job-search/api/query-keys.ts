/**
 * Keeping query keys in one place reduces typo risk and makes invalidation easier to follow.
 * React Query uses these keys as cache identifiers for the Job Search feature.
 */
export const jobSearchQueryKeys = {
  applications: ["job-search", "applications"] as const,
  template: ["job-search", "template"] as const,
  statusOptions: ["job-search", "status-options"] as const,
  timeline: (applicationId: string) => ["job-search", "timeline", applicationId] as const,
};
