package com.trackflow.bff.jobsearch.api;

import java.util.List;

/**
 * BFF DTO that presents the seeded Job Search template in product language.
 */
public record JobSearchTemplateResponse(
        String templateId,
        String name,
        String description,
        List<JobSearchTemplateFieldResponse> fields,
        List<JobSearchStatusOptionResponse> statuses
) {
}
