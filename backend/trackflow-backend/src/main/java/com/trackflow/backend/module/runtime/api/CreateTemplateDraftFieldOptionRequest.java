package com.trackflow.backend.module.runtime.api;

public record CreateTemplateDraftFieldOptionRequest(
        String value,
        String label,
        int displayOrder
) {
}
