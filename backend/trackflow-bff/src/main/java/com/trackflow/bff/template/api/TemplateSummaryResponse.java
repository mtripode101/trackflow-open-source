package com.trackflow.bff.template.api;

/**
 * Public-safe frontend template summary.
 */
public record TemplateSummaryResponse(
        String templateId,
        int templateVersion,
        String name,
        String description,
        String lifecycleStatus
) {
}
