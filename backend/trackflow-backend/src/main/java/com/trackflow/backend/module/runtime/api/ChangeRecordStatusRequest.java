package com.trackflow.backend.module.runtime.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Defines the request body used to change the status of a runtime record.
 *
 * @param workspaceId the workspace identifier
 * @param moduleInstanceId the module instance identifier
 * @param targetStatus the requested new status
 * @param actorId the actor identifier
 * @param correlationId the request correlation identifier
 */
public record ChangeRecordStatusRequest(
        @NotBlank String workspaceId,
        @NotBlank String moduleInstanceId,
        @NotBlank String targetStatus,
        @NotBlank String actorId,
        @NotBlank String correlationId
) {
}
