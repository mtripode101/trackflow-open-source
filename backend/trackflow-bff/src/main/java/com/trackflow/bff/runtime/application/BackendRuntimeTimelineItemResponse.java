package com.trackflow.bff.runtime.application;

import java.time.OffsetDateTime;
import java.util.Map;

public record BackendRuntimeTimelineItemResponse(
        String type,
        OffsetDateTime createdAt,
        String actor,
        String message,
        Map<String, Object> metadata
) {
}
