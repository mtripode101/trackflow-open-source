package com.trackflow.backend.module.runtime.api;

/**
 * Exposes the public-safe summary of one active template.
 */
public record TemplateSummaryResponse(
        String templateId,
        int templateVersion,
        String name,
        String description
) {
}
