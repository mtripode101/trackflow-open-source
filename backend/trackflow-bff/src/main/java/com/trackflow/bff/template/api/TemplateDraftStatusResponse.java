package com.trackflow.bff.template.api;

public record TemplateDraftStatusResponse(
        String statusValue,
        String label,
        int displayOrder
) {
}
