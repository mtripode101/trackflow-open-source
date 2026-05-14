package com.trackflow.bff.template.application;

public record BackendCreateTemplateDraftFieldRequest(
        String fieldKey,
        String label,
        String fieldType,
        boolean required,
        int displayOrder,
        java.util.List<BackendCreateTemplateDraftFieldOptionRequest> options
) {
}
