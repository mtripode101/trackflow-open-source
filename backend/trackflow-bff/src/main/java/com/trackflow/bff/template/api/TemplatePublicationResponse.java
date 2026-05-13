package com.trackflow.bff.template.api;

public record TemplatePublicationResponse(
        boolean published,
        TemplateValidationResultResponse validation,
        TemplateDraftResponse template
) {
}
