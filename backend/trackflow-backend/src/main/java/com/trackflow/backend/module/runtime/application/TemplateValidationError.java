package com.trackflow.backend.module.runtime.application;

public record TemplateValidationError(
        String code,
        String field,
        String message
) {
}
