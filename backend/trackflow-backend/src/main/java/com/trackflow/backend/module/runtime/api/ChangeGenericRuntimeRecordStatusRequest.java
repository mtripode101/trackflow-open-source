package com.trackflow.backend.module.runtime.api;

public record ChangeGenericRuntimeRecordStatusRequest(
        String workspaceId,
        String moduleInstanceId,
        String actorId,
        String status
) {
}
