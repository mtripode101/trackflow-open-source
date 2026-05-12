package com.trackflow.backend.module.runtime.api;

public record CreateTemplateDraftStatusRequest(
        String statusValue,
        String label,
        int displayOrder
) {
}
