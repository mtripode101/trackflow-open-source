package com.trackflow.bff.template.api;

import java.util.List;

public record TemplateDetailResponse(
        String templateId,
        String name,
        String description,
        String lifecycleStatus,
        List<TemplateFieldResponse> fields,
        List<TemplateStatusResponse> statuses
) {
}
