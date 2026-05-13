package com.trackflow.backend.module.runtime.api;

import java.util.List;

public record TemplateValidationResultResponse(
        boolean valid,
        List<TemplateValidationErrorResponse> errors
) {
}
