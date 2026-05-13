package com.trackflow.bff.template.api;

import java.util.List;

public record TemplateValidationResultResponse(
        boolean valid,
        List<TemplateValidationErrorResponse> errors
) {
}
