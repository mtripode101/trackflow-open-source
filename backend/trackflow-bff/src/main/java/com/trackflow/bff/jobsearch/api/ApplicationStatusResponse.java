package com.trackflow.bff.jobsearch.api;

import java.time.OffsetDateTime;

/**
 * Represents the response returned after a Job Search application status change.
 *
 * @param applicationId the application identifier
 * @param previousStatus the previous status, if any
 * @param currentStatus the current status
 * @param changedAt the change timestamp
 */
public record ApplicationStatusResponse(
        String applicationId,
        String previousStatus,
        String currentStatus,
        OffsetDateTime changedAt
) {
}
