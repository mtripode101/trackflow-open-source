package com.trackflow.bff.template.application;

import java.util.List;

public record BackendTemplateDraftResponse(
        String templateId,
        int templateVersion,
        String lifecycleStatus,
        String name,
        String description,
        String recordType,
        String initialStatus,
        List<BackendTemplateDraftFieldResponse> fields,
        List<BackendTemplateDraftStatusResponse> statuses
) {
}
