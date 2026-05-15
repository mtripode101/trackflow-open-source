package com.trackflow.bff.runtime.api;

import java.time.OffsetDateTime;
import java.util.Map;

public record RuntimeTimelineItemResponse(
        String type,
        OffsetDateTime createdAt,
        String actor,
        String message,
        Map<String, Object> metadata
) {
}
