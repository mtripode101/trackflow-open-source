package com.trackflow.bff.runtime.api;

import java.util.List;

public record RuntimeTimelineResponse(List<RuntimeTimelineItemResponse> items) {
}
