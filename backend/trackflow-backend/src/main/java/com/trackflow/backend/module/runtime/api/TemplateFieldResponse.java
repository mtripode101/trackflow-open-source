package com.trackflow.backend.module.runtime.api;

/**
 * API DTO for one template field exposed by the internal runtime API.
 */
public record TemplateFieldResponse(
        String key,
        String label,
        String type,
        boolean required,
        java.util.List<TemplateFieldOptionResponse> options
) {
}
