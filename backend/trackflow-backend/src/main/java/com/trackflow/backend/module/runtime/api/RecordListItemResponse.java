package com.trackflow.backend.module.runtime.api;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Represents one runtime record item for list or pipeline queries.
 *
 * @param recordId the record identifier
 * @param publicId the public readable identifier
 * @param title the visible title
 * @param recordType the record type
 * @param status the current status, if available
 * @param createdAt the creation timestamp
 * @param updatedAt the update timestamp
 * @param fields the lightweight field map
 */
public record RecordListItemResponse(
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
