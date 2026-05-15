package com.trackflow.bff.runtime.api;

import com.trackflow.bff.runtime.application.RuntimeTemplateBffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected BFF entry point for generic runtime record creation.
 * The backend remains authoritative for template lifecycle and field validation.
 */
@RestController
@RequestMapping("/api/v1/runtime/templates")
@Tag(name = "Runtime Templates")
public class RuntimeTemplateController {

    private final RuntimeTemplateBffService runtimeTemplateBffService;

    public RuntimeTemplateController(RuntimeTemplateBffService runtimeTemplateBffService) {
        this.runtimeTemplateBffService = runtimeTemplateBffService;
    }

    @GetMapping("/{templateId}/records")
    @Operation(summary = "List runtime records for an active template")
    public RuntimeRecordListResponse listRecords(@PathVariable String templateId) {
        return runtimeTemplateBffService.listRecords(templateId);
    }

    @GetMapping("/{templateId}/records/{publicId}")
    @Operation(summary = "Get one runtime record for an active template")
    public RuntimeRecordResponse getRecord(
            @PathVariable String templateId,
            @PathVariable String publicId
    ) {
        return runtimeTemplateBffService.getRecord(templateId, publicId);
    }

    @PostMapping("/{templateId}/records")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a runtime record from an active template")
    public RuntimeRecordResponse createRecord(
            @PathVariable String templateId,
            @RequestBody CreateRuntimeRecordRequest request
    ) {
        return runtimeTemplateBffService.createRecord(templateId, request);
    }

    @PostMapping("/{templateId}/records/{publicId}/status")
    @Operation(summary = "Change one runtime record status")
    public RuntimeRecordResponse changeStatus(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestBody ChangeRuntimeRecordStatusRequest request
    ) {
        return runtimeTemplateBffService.changeStatus(templateId, publicId, request);
    }

    @PutMapping("/{templateId}/records/{publicId}")
    @Operation(summary = "Update one runtime record field values")
    public RuntimeRecordResponse updateRecord(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestBody UpdateRuntimeRecordRequest request
    ) {
        return runtimeTemplateBffService.updateRecord(templateId, publicId, request);
    }

    @GetMapping("/{templateId}/records/{publicId}/timeline")
    @Operation(summary = "Get one runtime record timeline")
    public RuntimeTimelineResponse getTimeline(
            @PathVariable String templateId,
            @PathVariable String publicId
    ) {
        return runtimeTemplateBffService.getTimeline(templateId, publicId);
    }

    @PostMapping("/{templateId}/records/{publicId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add one runtime record note")
    public RuntimeTimelineItemResponse addNote(
            @PathVariable String templateId,
            @PathVariable String publicId,
            @RequestBody CreateRuntimeNoteRequest request
    ) {
        return runtimeTemplateBffService.addNote(templateId, publicId, request);
    }
}
