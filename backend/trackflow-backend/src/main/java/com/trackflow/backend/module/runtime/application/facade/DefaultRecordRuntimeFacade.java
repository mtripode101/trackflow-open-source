package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.ChangeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateNoteRequest;
import com.trackflow.backend.module.runtime.api.NoteResponse;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.api.RecordStatusResponse;
import com.trackflow.backend.module.runtime.api.TimelineEntryResponse;
import com.trackflow.backend.module.runtime.application.RecordNoteService;
import com.trackflow.backend.module.runtime.application.RecordQueryService;
import com.trackflow.backend.module.runtime.application.RecordStatusService;
import com.trackflow.backend.module.runtime.application.RecordTimelineService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Default facade for runtime record operations.
 */
@Service
public class DefaultRecordRuntimeFacade implements RecordRuntimeFacade {

    private final RecordStatusService recordStatusService;
    private final RecordNoteService recordNoteService;
    private final RecordTimelineService recordTimelineService;
    private final RecordQueryService recordQueryService;

    public DefaultRecordRuntimeFacade(
            RecordStatusService recordStatusService,
            RecordNoteService recordNoteService,
            RecordTimelineService recordTimelineService,
            RecordQueryService recordQueryService
    ) {
        this.recordStatusService = recordStatusService;
        this.recordNoteService = recordNoteService;
        this.recordTimelineService = recordTimelineService;
        this.recordQueryService = recordQueryService;
    }

    @Override
    public List<RecordListItemResponse> listRecords(
            String workspaceId,
            String moduleInstanceId,
            String recordType
    ) {
        return recordQueryService.listRecords(workspaceId, moduleInstanceId, recordType);
    }

    @Override
    public RecordStatusResponse changeStatus(
            String recordId,
            ChangeRecordStatusRequest request
    ) {
        return recordStatusService.changeStatus(recordId, request);
    }

    @Override
    public NoteResponse addNote(
            String recordId,
            CreateNoteRequest request
    ) {
        return recordNoteService.addNote(recordId, request);
    }

    @Override
    public List<TimelineEntryResponse> getTimeline(
            String recordId,
            String workspaceId,
            String moduleInstanceId
    ) {
        return recordTimelineService.getTimeline(recordId, workspaceId, moduleInstanceId);
    }
}
