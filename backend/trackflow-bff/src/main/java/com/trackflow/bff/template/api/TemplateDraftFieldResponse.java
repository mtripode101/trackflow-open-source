package com.trackflow.bff.template.api;

public record TemplateDraftFieldResponse(
        String fieldKey,
        String label,
        String fieldType,
        boolean required,
        int displayOrder,
        java.util.List<TemplateDraftFieldOptionResponse> options
) {
}
