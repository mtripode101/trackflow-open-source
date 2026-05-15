package com.trackflow.bff.runtime.application;

import java.util.List;

public record BackendRuntimeTimelineResponse(List<BackendRuntimeTimelineItemResponse> items) {
}
