package com.trackflow.bff.runtime.application;

import java.time.OffsetDateTime;
import java.util.Map;

public record BackendRuntimeRecordResponse(
        String recordId,
        String publicId,
        String templateId,
        int templateVersion,
        String recordType,
        String status,
        String createdBy,
        String ownedBy,
        OffsetDateTime createdAt,
        Map<String, String> fieldValues
) {
}
