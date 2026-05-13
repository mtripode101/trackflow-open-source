package com.trackflow.bff.template.application;

public record BackendTemplatePublicationResponse(
        boolean published,
        BackendTemplateValidationResultResponse validation,
        BackendTemplateDraftResponse template
) {
}
