package com.trackflow.bff.template.application;

/**
 * Mirrors the backend internal active template summary response.
 */
public record BackendTemplateSummaryResponse(
        String templateId,
        int templateVersion,
        String name,
        String description
) {
}
