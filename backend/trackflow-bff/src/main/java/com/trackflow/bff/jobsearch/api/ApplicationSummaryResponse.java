package com.trackflow.bff.jobsearch.api;

import java.time.OffsetDateTime;

/**
 * Represents one Job Search application item in the list or pipeline view.
 *
 * @param applicationId the application identifier
 * @param publicId the readable public identifier
 * @param title the visible title
 * @param company the company name
 * @param role the role title
 * @param status the current status, if available
 * @param createdAt the creation timestamp
 * @param updatedAt the last update timestamp
 */
public record ApplicationSummaryResponse(
        String applicationId,
        String publicId,
        String title,
        String company,
        String role,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
