package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.ChangeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateNoteRequest;
import com.trackflow.backend.module.runtime.api.NoteResponse;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.api.RecordStatusResponse;
import com.trackflow.backend.module.runtime.api.TimelineEntryResponse;
import java.util.List;

/**
 * Application boundary for runtime record operations.
 */
public interface RecordRuntimeFacade {

    List<RecordListItemResponse> listRecords(
            String workspaceId,
            String moduleInstanceId,
            String recordType
    );

    RecordStatusResponse changeStatus(
            String recordId,
            ChangeRecordStatusRequest request
    );

    NoteResponse addNote(
            String recordId,
            CreateNoteRequest request
    );

    List<TimelineEntryResponse> getTimeline(
            String recordId,
            String workspaceId,
            String moduleInstanceId
    );
}
