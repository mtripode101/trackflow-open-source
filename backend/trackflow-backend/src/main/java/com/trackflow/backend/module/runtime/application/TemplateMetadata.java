package com.trackflow.backend.module.runtime.application;

import java.util.List;

/**
 * Describes one seeded runtime template.
 * The MVP keeps this as metadata, not as a full template engine.
 */
public record TemplateMetadata(
        String templateId,
        int templateVersion,
        String name,
        String description,
        List<TemplateFieldMetadata> fields,
        List<TemplateStatusMetadata> statuses
) {
}
