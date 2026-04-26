package com.trackflow.bff.jobsearch.api;

import java.time.OffsetDateTime;

/**
 * Represents the response returned to the frontend after application creation.
 *
 * @param applicationId the application record identifier
 * @param publicId the readable public identifier
 * @param title the visible title
 * @param company the company
 * @param role the role
 * @param status the current status
 * @param createdAt the creation timestamp
 */
public record ApplicationResponse(
        String applicationId,
        String publicId,
        String title,
        String company,
        String role,
        String status,
        OffsetDateTime createdAt
) {
}

