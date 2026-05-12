package com.trackflow.backend.module.runtime.application;

/**
 * Exposes a public-safe summary for one active persisted template.
 */
public record TemplateSummary(
        String templateId,
        int templateVersion,
        String name,
        String description
) {
}
