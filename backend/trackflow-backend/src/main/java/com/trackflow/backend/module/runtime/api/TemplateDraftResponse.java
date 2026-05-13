package com.trackflow.backend.module.runtime.api;

import java.util.List;

public record TemplateDraftResponse(
        String templateId,
        int templateVersion,
        String lifecycleStatus,
        String name,
        String description,
        String recordType,
        String initialStatus,
        List<TemplateDraftFieldResponse> fields,
        List<TemplateDraftStatusResponse> statuses
) {
}
