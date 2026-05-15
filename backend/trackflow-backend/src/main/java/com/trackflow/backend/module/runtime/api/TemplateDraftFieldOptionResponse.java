package com.trackflow.backend.module.runtime.api;

public record TemplateDraftFieldOptionResponse(
        String value,
        String label,
        int displayOrder
) {
}
