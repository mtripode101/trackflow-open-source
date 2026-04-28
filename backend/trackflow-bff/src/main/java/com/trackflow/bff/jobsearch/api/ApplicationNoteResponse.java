package com.trackflow.bff.jobsearch.api;

import java.time.OffsetDateTime;

/**
 * Represents the response returned after a note is added to an application.
 *
 * @param noteId the note identifier
 * @param applicationId the application identifier
 * @param text the note text
 * @param createdAt the creation timestamp
 */
public record ApplicationNoteResponse(
        String noteId,
        String applicationId,
        String text,
        OffsetDateTime createdAt
) {
}
