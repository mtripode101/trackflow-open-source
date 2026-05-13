package com.trackflow.bff.template.api;

public record CreateTemplateDraftStatusRequest(
        String statusValue,
        String label,
        int displayOrder
) {
}
