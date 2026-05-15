package com.trackflow.bff.runtime.application;

import java.util.Map;

public record BackendUpdateRuntimeRecordRequest(
        String workspaceId,
        String moduleInstanceId,
        String actorId,
        Map<String, Object> fieldValues
) {
}
