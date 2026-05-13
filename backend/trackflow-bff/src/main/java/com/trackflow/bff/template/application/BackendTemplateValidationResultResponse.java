package com.trackflow.bff.template.application;

import java.util.List;

public record BackendTemplateValidationResultResponse(
        boolean valid,
        List<BackendTemplateValidationErrorResponse> errors
) {
}
