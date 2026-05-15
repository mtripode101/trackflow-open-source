package com.trackflow.backend.module.runtime.application;

/**
 * Describes one field that a template-backed record can capture.
 */
public record TemplateFieldMetadata(
        String key,
        String label,
        String type,
        boolean required,
        java.util.List<TemplateFieldOptionMetadata> options
) {
}
