package com.trackflow.bff.template.application;

import java.util.List;

public record BackendCreateTemplateDraftRequest(
        String templateId,
        String name,
        String description,
        String recordType,
        String initialStatus,
        List<BackendCreateTemplateDraftFieldRequest> fields,
        List<BackendCreateTemplateDraftStatusRequest> statuses
) {
}
