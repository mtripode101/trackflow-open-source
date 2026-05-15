package com.trackflow.backend.module.runtime.api;

public record CreateTemplateDraftFieldRequest(
        String fieldKey,
        String label,
        String fieldType,
        boolean required,
        int displayOrder,
        java.util.List<CreateTemplateDraftFieldOptionRequest> options
) {
}
