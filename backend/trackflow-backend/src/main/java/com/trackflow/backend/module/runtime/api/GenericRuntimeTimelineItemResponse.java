package com.trackflow.backend.module.runtime.api;

import java.time.OffsetDateTime;
import java.util.Map;

public record GenericRuntimeTimelineItemResponse(
        String type,
        OffsetDateTime createdAt,
        String actor,
        String message,
        Map<String, Object> metadata
) {
}
