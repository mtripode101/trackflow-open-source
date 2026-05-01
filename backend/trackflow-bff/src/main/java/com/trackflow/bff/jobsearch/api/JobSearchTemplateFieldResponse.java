package com.trackflow.bff.jobsearch.api;

/**
 * Frontend-facing description of one field in the Job Search seeded template.
 */
public record JobSearchTemplateFieldResponse(
        String key,
        String label,
        String type,
        boolean required
) {
}
