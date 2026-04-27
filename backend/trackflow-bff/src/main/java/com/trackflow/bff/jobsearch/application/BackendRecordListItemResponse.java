package com.trackflow.bff.jobsearch.application;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Mirrors the backend generic record list item contract.
 */
public record BackendRecordListItemResponse(
        String recordId,
        String publicId,
        String title,
        String recordType,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Map<String, String> fields
) {
}
