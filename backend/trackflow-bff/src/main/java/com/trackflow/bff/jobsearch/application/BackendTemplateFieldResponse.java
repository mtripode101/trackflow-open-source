package com.trackflow.bff.jobsearch.application;

/**
 * Mirrors one field from the backend internal template metadata API.
 */
public record BackendTemplateFieldResponse(
        String key,
        String label,
        String type,
        boolean required
) {
}
