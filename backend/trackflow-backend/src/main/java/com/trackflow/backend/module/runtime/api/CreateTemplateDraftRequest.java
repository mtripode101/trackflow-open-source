package com.trackflow.backend.module.runtime.api;

import java.util.List;

public record CreateTemplateDraftRequest(
        String templateId,
        String name,
        String description,
        String recordType,
        String initialStatus,
        List<CreateTemplateDraftFieldRequest> fields,
        List<CreateTemplateDraftStatusRequest> statuses
) {
}
