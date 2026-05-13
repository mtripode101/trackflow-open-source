package com.trackflow.bff.template.application;

public record BackendTemplateValidationErrorResponse(
        String code,
        String field,
        String message
) {
}
