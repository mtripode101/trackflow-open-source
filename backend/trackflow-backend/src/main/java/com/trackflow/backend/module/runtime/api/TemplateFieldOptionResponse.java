package com.trackflow.backend.module.runtime.api;

/**
 * API DTO for one template field option exposed by the internal runtime API.
 */
public record TemplateFieldOptionResponse(
        String value,
        String label
) {
}
