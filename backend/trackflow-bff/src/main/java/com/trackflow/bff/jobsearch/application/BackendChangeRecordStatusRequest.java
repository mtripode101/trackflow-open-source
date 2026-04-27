package com.trackflow.bff.jobsearch.application;

/**
 * Defines the backend request forwarded by the BFF for a generic record status change.
 */
public record BackendChangeRecordStatusRequest(
        String workspaceId,
        String moduleInstanceId,
        String targetStatus,
        String actorId,
        String correlationId
) {
}
