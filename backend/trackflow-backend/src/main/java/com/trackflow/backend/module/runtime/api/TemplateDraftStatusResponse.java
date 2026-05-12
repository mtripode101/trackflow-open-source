package com.trackflow.backend.module.runtime.api;

public record TemplateDraftStatusResponse(
        String statusValue,
        String label,
        int displayOrder
) {
}
