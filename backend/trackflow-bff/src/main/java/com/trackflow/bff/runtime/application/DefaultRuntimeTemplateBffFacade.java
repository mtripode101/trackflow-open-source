package com.trackflow.bff.runtime.application;

import com.trackflow.bff.runtime.api.ChangeRuntimeRecordStatusRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeNoteRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineItemResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineResponse;
import com.trackflow.bff.runtime.api.UpdateRuntimeRecordRequest;
import org.springframework.stereotype.Service;

/**
 * Default delegating implementation for the BFF runtime facade.
 *
 * <p>The implementation remains intentionally thin: the existing BFF service keeps
 * all backend communication and runtime context propagation responsibilities.</p>
 */
@Service
public class DefaultRuntimeTemplateBffFacade implements RuntimeTemplateBffFacade {

    private final RuntimeTemplateBffService runtimeTemplateBffService;

    public DefaultRuntimeTemplateBffFacade(RuntimeTemplateBffService runtimeTemplateBffService) {
        this.runtimeTemplateBffService = runtimeTemplateBffService;
    }

    @Override
    public RuntimeRecordListResponse listRecords(String templateId) {
        return runtimeTemplateBffService.listRecords(templateId);
    }

    @Override
    public RuntimeRecordResponse getRecord(String templateId, String publicId) {
        return runtimeTemplateBffService.getRecord(templateId, publicId);
    }

    @Override
    public RuntimeRecordResponse createRecord(String templateId, CreateRuntimeRecordRequest request) {
        return runtimeTemplateBffService.createRecord(templateId, request);
    }

    @Override
    public RuntimeRecordResponse changeStatus(
            String templateId,
            String publicId,
            ChangeRuntimeRecordStatusRequest request
    ) {
        return runtimeTemplateBffService.changeStatus(templateId, publicId, request);
    }

    @Override
    public RuntimeRecordResponse updateRecord(
            String templateId,
            String publicId,
            UpdateRuntimeRecordRequest request
    ) {
        return runtimeTemplateBffService.updateRecord(templateId, publicId, request);
    }

    @Override
    public RuntimeTimelineResponse getTimeline(String templateId, String publicId) {
        return runtimeTemplateBffService.getTimeline(templateId, publicId);
    }

    @Override
    public RuntimeTimelineItemResponse addNote(
            String templateId,
            String publicId,
            CreateRuntimeNoteRequest request
    ) {
        return runtimeTemplateBffService.addNote(templateId, publicId, request);
    }
}
