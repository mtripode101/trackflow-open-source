package com.trackflow.bff.runtime.application;

public record BackendChangeRuntimeRecordStatusRequest(
        String workspaceId,
        String moduleInstanceId,
        String actorId,
        String status
) {
}
