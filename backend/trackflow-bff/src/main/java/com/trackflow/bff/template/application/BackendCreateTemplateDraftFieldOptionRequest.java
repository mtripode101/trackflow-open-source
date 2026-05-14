package com.trackflow.bff.template.application;

public record BackendCreateTemplateDraftFieldOptionRequest(
        String value,
        String label,
        int displayOrder
) {
}
