package com.trackflow.backend.module.runtime.application;

/**
 * Describes one static option available to a select template field.
 */
public record TemplateFieldOptionMetadata(
        String value,
        String label
) {
}
