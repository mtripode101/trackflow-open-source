package com.trackflow.bff.template.application;

import java.util.List;

public record BackendTemplateDetailResponse(
        String templateId,
        String name,
        String description,
        List<BackendTemplateFieldResponse> fields,
        List<BackendTemplateStatusResponse> statuses
) {
}
