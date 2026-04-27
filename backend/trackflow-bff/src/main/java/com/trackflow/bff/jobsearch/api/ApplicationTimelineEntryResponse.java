package com.trackflow.bff.jobsearch.api;

import java.time.OffsetDateTime;

/**
 * Represents one timeline entry shown for a Job Search application.
 *
 * @param entryId the timeline entry identifier
 * @param entryType the semantic entry type
 * @param source the source category
 * @param occurredAt the entry timestamp
 * @param title the short entry title
 * @param description the readable description
 */
public record ApplicationTimelineEntryResponse(
        String entryId,
        String entryType,
        String source,
        OffsetDateTime occurredAt,
        String title,
        String description
) {
}
