package com.trackflow.bff.jobsearch.application;

import java.time.OffsetDateTime;

/**
 * Mirrors the backend generic record status response contract.
 */
public record BackendRecordStatusResponse(
        String recordId,
        String recordType,
        String previousStatus,
        String currentStatus,
        OffsetDateTime changedAt
) {
}
