package com.trackflow.bff.template.api;

public record CreateTemplateDraftFieldOptionRequest(
        String value,
        String label,
        int displayOrder
) {
}
