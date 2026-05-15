package com.trackflow.bff.runtime.api;

import java.util.Map;

public record UpdateRuntimeRecordRequest(Map<String, Object> fieldValues) {
}
