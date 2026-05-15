package com.trackflow.bff.template.api;

public record CreateTemplateDraftFieldRequest(
        String fieldKey,
        String label,
        String fieldType,
        boolean required,
        int displayOrder,
        java.util.List<CreateTemplateDraftFieldOptionRequest> options
) {
}
