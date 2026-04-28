package com.trackflow.bff.jobsearch.application;

/**
 * Defines the backend request forwarded by the BFF for generic record note creation.
 */
public record BackendCreateNoteRequest(
        String workspaceId,
        String moduleInstanceId,
        String text,
        String actorId,
        String correlationId
) {
}
