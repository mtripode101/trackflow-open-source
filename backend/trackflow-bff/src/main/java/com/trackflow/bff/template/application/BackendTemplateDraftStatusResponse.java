package com.trackflow.bff.template.application;

public record BackendTemplateDraftStatusResponse(
        String statusValue,
        String label,
        int displayOrder
) {
}
