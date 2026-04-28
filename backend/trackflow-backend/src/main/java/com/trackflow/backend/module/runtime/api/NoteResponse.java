package com.trackflow.backend.module.runtime.api;

import java.time.OffsetDateTime;

/**
 * Represents the response returned after a note is created for a record.
 *
 * @param noteId the note identifier
 * @param recordId the record identifier
 * @param recordType the record type
 * @param text the note text
 * @param createdAt the creation timestamp
 */
public record NoteResponse(
        String noteId,
        String recordId,
        String recordType,
        String text,
        OffsetDateTime createdAt
) {
}
