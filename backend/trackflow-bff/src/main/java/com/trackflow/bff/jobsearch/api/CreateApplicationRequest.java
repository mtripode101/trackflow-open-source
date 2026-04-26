package com.trackflow.bff.jobsearch.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Defines the BFF request used to create a Job Search application.
 *
 * @param workspaceId the workspace identifier
 * @param company the company name
 * @param role the role title
 * @param jobLink an optional job link
 * @param notes an optional note
 */
public record CreateApplicationRequest(
        @NotBlank String workspaceId,
        @NotBlank String company,
        @NotBlank String role,
        String jobLink,
        String notes
) {
}

