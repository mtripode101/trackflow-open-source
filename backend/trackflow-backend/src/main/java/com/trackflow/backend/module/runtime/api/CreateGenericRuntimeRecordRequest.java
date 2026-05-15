package com.trackflow.backend.module.runtime.api;

import java.util.Map;

public record CreateGenericRuntimeRecordRequest(
        String workspaceId,
        String moduleInstanceId,
        String actorId,
        Map<String, Object> fieldValues
) {
}
