package com.trackflow.bff.runtime.application;

public record BackendCreateRuntimeNoteRequest(
        String workspaceId,
        String moduleInstanceId,
        String actorId,
        String note
) {
}
