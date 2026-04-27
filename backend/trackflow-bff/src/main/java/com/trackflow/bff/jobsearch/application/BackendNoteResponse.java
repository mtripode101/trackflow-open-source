package com.trackflow.bff.jobsearch.application;

import java.time.OffsetDateTime;

/**
 * Mirrors the backend generic note response contract.
 */
public record BackendNoteResponse(
        String noteId,
        String recordId,
        String recordType,
        String text,
        OffsetDateTime createdAt
) {
}
