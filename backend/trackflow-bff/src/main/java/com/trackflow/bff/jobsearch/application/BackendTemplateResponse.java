package com.trackflow.bff.jobsearch.application;

import java.util.List;

/**
 * Mirrors the backend generic template metadata response.
 */
public record BackendTemplateResponse(
        String templateId,
        String name,
        String description,
        List<BackendTemplateFieldResponse> fields,
        List<BackendTemplateStatusResponse> statuses
) {
}
