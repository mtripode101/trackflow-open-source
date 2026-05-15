package com.trackflow.backend.module.runtime.api;

public record TemplateDraftFieldResponse(
        String fieldKey,
        String label,
        String fieldType,
        boolean required,
        int displayOrder,
        java.util.List<TemplateDraftFieldOptionResponse> options
) {
}
