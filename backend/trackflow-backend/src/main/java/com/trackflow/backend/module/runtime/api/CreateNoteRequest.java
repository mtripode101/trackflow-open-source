package com.trackflow.backend.module.runtime.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Defines the request body used to create a runtime note for a record.
 *
 * @param workspaceId the workspace identifier
 * @param moduleInstanceId the module instance identifier
 * @param text the note text
 * @param actorId the actor identifier
 * @param correlationId the request correlation identifier
 */
public record CreateNoteRequest(
        @NotBlank String workspaceId,
        @NotBlank String moduleInstanceId,
        @NotBlank String text,
        @NotBlank String actorId,
        @NotBlank String correlationId
) {
}
