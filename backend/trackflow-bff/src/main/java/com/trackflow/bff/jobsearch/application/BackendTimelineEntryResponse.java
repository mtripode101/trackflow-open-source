package com.trackflow.bff.jobsearch.application;

import java.time.OffsetDateTime;

/**
 * Mirrors the backend generic timeline response contract.
 */
public record BackendTimelineEntryResponse(
        String entryId,
        String entryType,
        String source,
        OffsetDateTime occurredAt,
        String title,
        String description
) {
}
