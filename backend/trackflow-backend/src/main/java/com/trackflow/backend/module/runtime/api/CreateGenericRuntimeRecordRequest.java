package com.trackflow.backend.module.runtime.api;

import java.util.Map;

public record CreateGenericRuntimeRecordRequest(
        Map<String, Object> fieldValues
) {
}
