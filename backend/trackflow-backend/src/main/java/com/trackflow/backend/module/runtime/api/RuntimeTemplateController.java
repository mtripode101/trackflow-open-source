package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal/runtime/templates")
@Tag(name = "Runtime Templates")
public class RuntimeTemplateController {

    private final GenericRecordRuntimeService genericRecordRuntimeService;

    public RuntimeTemplateController(GenericRecordRuntimeService genericRecordRuntimeService) {
        this.genericRecordRuntimeService = genericRecordRuntimeService;
    }

    @GetMapping("/{templateId}/records")
    @Operation(summary = "List runtime records for an active template")
    public GenericRuntimeRecordListResponse listRecords(
            @PathVariable String templateId,
            @RequestParam String workspaceId,
            @RequestParam String moduleInstanceId
    ) {
        return new GenericRuntimeRecordListResponse(
                genericRecordRuntimeService.listRecords(templateId, workspaceId, moduleInstanceId)
        );
    }

    @GetMapping("/{templateId}/records/{publicId}")
    @Operation(summary = "Get one runtime record for an active template")
    public GenericRuntimeRecordSummaryResponse getRecord(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestParam String workspaceId,
            @RequestParam String moduleInstanceId
    ) {
        return genericRecordRuntimeService.getRecord(templateId, publicId, workspaceId, moduleInstanceId);
    }

    @PostMapping("/{templateId}/records")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a generic runtime record from an active template")
    public GenericRuntimeRecordResponse createRecord(
            @PathVariable String templateId,
            @RequestBody CreateGenericRuntimeRecordRequest request
    ) {
        return genericRecordRuntimeService.createRecord(templateId, request);
    }

    @PostMapping("/{templateId}/records/{publicId}/status")
    @Operation(summary = "Change one runtime record status")
    public GenericRuntimeRecordSummaryResponse changeStatus(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestBody ChangeGenericRuntimeRecordStatusRequest request
    ) {
        return genericRecordRuntimeService.changeStatus(templateId, publicId, request);
    }

    @PutMapping("/{templateId}/records/{publicId}")
    @Operation(summary = "Update one runtime record field values")
    public GenericRuntimeRecordSummaryResponse updateRecord(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestBody UpdateGenericRuntimeRecordRequest request
    ) {
        return genericRecordRuntimeService.updateRecord(templateId, publicId, request);
    }

    @GetMapping("/{templateId}/records/{publicId}/timeline")
    @Operation(summary = "Get one runtime record timeline")
    public GenericRuntimeTimelineResponse getTimeline(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestParam String workspaceId,
            @RequestParam String moduleInstanceId
    ) {
        return new GenericRuntimeTimelineResponse(
                genericRecordRuntimeService.getTimeline(templateId, publicId, workspaceId, moduleInstanceId)
        );
    }

    @PostMapping("/{templateId}/records/{publicId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add one runtime record note")
    public GenericRuntimeTimelineItemResponse addNote(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestBody CreateGenericRuntimeNoteRequest request
    ) {
        return genericRecordRuntimeService.addNote(templateId, publicId, request);
    }
}
