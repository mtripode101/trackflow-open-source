package com.trackflow.bff.template.api;

public record TemplateFieldResponse(
        String key,
        String label,
        String type,
        boolean required,
        java.util.List<TemplateFieldOptionResponse> options
) {
}
