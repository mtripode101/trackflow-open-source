package com.trackflow.bff.template.application;

public record BackendTemplateFieldResponse(
        String key,
        String label,
        String type,
        boolean required,
        java.util.List<BackendTemplateFieldOptionResponse> options
) {
}
