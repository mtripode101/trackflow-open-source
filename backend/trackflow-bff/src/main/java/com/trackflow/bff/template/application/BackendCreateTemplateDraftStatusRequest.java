package com.trackflow.bff.template.application;

public record BackendCreateTemplateDraftStatusRequest(
        String statusValue,
        String label,
        int displayOrder
) {
}
