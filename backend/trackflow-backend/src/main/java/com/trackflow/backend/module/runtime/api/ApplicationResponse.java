package com.trackflow.backend.module.runtime.api;

import java.time.OffsetDateTime;

/**
 * Represents the API response after an application is created.
 *
 * @param applicationId the technical record identifier
 * @param publicId the public readable identifier
 * @param title the visible title
 * @param company the company name
 * @param role the role name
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

