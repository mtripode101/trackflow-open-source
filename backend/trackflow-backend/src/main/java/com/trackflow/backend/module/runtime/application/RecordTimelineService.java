package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.TimelineEntryResponse;
import java.util.List;

/**
 * Builds the timeline view of a generic runtime record.
 */
public interface RecordTimelineService {

    List<TimelineEntryResponse> getTimeline(String recordId, String workspaceId, String moduleInstanceId);
}
