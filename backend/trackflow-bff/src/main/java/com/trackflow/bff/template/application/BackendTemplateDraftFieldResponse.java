package com.trackflow.bff.template.application;

public record BackendTemplateDraftFieldResponse(
        String fieldKey,
        String label,
        String fieldType,
        boolean required,
        int displayOrder,
        java.util.List<BackendTemplateDraftFieldOptionResponse> options
) {
}
