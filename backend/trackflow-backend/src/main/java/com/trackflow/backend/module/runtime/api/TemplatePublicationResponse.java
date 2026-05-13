package com.trackflow.backend.module.runtime.api;

public record TemplatePublicationResponse(
        boolean published,
        TemplateValidationResultResponse validation,
        TemplateDraftResponse template
) {
}
