package com.trackflow.backend.module.runtime.api;

public record TemplateValidationErrorResponse(
        String code,
        String field,
        String message
) {
}
