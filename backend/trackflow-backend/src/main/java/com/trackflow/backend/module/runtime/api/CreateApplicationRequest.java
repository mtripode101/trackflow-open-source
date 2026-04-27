package com.trackflow.backend.module.runtime.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Defines the request body used to create a Job Search application record.
 *
 * @param workspaceId the workspace that owns the record
 * @param moduleInstanceId the module instance that owns the record
 * @param company the company name
 * @param role the role title
 * @param jobLink an optional job link
 * @param notes an optional note
 * @param actorId the actor identifier forwarded by the BFF
 * @param correlationId the request correlation identifier
 */
public record CreateApplicationRequest(
        @NotBlank String workspaceId,
        @NotBlank String moduleInstanceId,
        @NotBlank String company,
        @NotBlank String role,
        String jobLink,
        String notes,
        @NotBlank String actorId,
        @NotBlank String correlationId
) {
}
