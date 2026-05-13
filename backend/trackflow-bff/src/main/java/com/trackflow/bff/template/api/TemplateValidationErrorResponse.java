package com.trackflow.bff.template.api;

public record TemplateValidationErrorResponse(
        String code,
        String field,
        String message
) {
}
