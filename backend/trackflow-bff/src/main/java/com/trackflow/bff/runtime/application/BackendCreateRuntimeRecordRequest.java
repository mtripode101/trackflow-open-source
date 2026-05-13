package com.trackflow.bff.runtime.application;

import java.util.Map;

public record BackendCreateRuntimeRecordRequest(
        Map<String, Object> fieldValues
) {
}
