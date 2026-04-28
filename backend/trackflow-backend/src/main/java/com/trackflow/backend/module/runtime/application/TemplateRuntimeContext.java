package com.trackflow.backend.module.runtime.application;

/**
 * Represents the minimal seeded template context required by the MVP runtime.
 *
 * @param templateId the seeded template identifier
 * @param recordType the template-defined runtime record type
 * @param initialStatus the template-defined initial status
 */
public record TemplateRuntimeContext(
        String templateId,
        String recordType,
        String initialStatus
) {
}
