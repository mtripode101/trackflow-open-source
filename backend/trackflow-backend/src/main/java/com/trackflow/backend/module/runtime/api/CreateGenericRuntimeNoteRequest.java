package com.trackflow.backend.module.runtime.api;

public record CreateGenericRuntimeNoteRequest(
        String workspaceId,
        String moduleInstanceId,
        String actorId,
        String note
) {
}
