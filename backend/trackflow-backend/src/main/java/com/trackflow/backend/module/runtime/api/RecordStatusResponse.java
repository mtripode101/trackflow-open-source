package com.trackflow.backend.module.runtime.api;

import java.time.OffsetDateTime;

/**
 * Represents the response returned after a runtime record status change.
 *
 * @param recordId the record identifier
 * @param recordType the record type
 * @param previousStatus the previous status, if any
 * @param currentStatus the current status
 * @param changedAt the change timestamp
 */
public record RecordStatusResponse(
        String recordId,
        String recordType,
        String previousStatus,
        String currentStatus,
        OffsetDateTime changedAt
) {
}
