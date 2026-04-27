package com.trackflow.backend.module.runtime.api;

import java.time.OffsetDateTime;

/**
 * Represents one timeline entry for a runtime record.
 *
 * @param entryId the entry identifier
 * @param entryType the semantic entry type
 * @param source the timeline source
 * @param occurredAt the entry timestamp
 * @param title the short entry title
 * @param description the readable entry description
 */
public record TimelineEntryResponse(
        String entryId,
        String entryType,
        String source,
        OffsetDateTime occurredAt,
        String title,
        String description
) {
}
