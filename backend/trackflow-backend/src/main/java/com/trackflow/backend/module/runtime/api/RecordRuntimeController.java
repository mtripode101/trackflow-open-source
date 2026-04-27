package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.RecordNoteService;
import com.trackflow.backend.module.runtime.application.RecordQueryService;
import com.trackflow.backend.module.runtime.application.RecordStatusService;
import com.trackflow.backend.module.runtime.application.RecordTimelineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes generic runtime endpoints for records, notes, statuses, and timeline history.
 */
@RestController
@RequestMapping("/api/v1/internal/records")
@Tag(name = "Runtime Records")
public class RecordRuntimeController {

    private final RecordStatusService recordStatusService;
    private final RecordNoteService recordNoteService;
    private final RecordTimelineService recordTimelineService;
    private final RecordQueryService recordQueryService;

    public RecordRuntimeController(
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

    @GetMapping
    @Operation(summary = "List runtime records for one module instance and record type")
    public List<RecordListItemResponse> listRecords(
            @RequestParam String workspaceId,
            @RequestParam String moduleInstanceId,
            @RequestParam String recordType
    ) {
        return recordQueryService.listRecords(workspaceId, moduleInstanceId, recordType);
    }

    @PostMapping("/{recordId}/status-changes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Change the status of a runtime record")
    public RecordStatusResponse changeStatus(
            @PathVariable String recordId,
            @Valid @RequestBody ChangeRecordStatusRequest request
    ) {
        return recordStatusService.changeStatus(recordId, request);
    }

    @PostMapping("/{recordId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a note to a runtime record")
    public NoteResponse addNote(
            @PathVariable String recordId,
            @Valid @RequestBody CreateNoteRequest request
    ) {
        return recordNoteService.addNote(recordId, request);
    }

    @GetMapping("/{recordId}/timeline")
    @Operation(summary = "Get the timeline of a runtime record")
    public List<TimelineEntryResponse> getTimeline(
            @PathVariable String recordId,
            @RequestParam String workspaceId,
            @RequestParam String moduleInstanceId
    ) {
        return recordTimelineService.getTimeline(recordId, workspaceId, moduleInstanceId);
    }
}
