package com.trackflow.backend.module.runtime.application;

import java.util.List;

public record TemplateValidationResult(
        boolean valid,
        List<TemplateValidationError> errors
) {
    public static TemplateValidationResult fromErrors(List<TemplateValidationError> errors) {
        return new TemplateValidationResult(errors.isEmpty(), List.copyOf(errors));
    }
}
