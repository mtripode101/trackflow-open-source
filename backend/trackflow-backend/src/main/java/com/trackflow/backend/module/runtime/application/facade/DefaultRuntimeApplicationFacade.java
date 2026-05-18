package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.ChangeGenericRuntimeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeNoteRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordSummaryResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeTimelineItemResponse;
import com.trackflow.backend.module.runtime.api.UpdateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DefaultRuntimeApplicationFacade implements RuntimeApplicationFacade {

    private final GenericRecordRuntimeService genericRecordRuntimeService;

    public DefaultRuntimeApplicationFacade(GenericRecordRuntimeService genericRecordRuntimeService) {
        this.genericRecordRuntimeService = genericRecordRuntimeService;
    }

    @Override
    public GenericRuntimeRecordResponse createRecord(String templateId, CreateGenericRuntimeRecordRequest request) {
        return genericRecordRuntimeService.createRecord(templateId, request);
    }

    @Override
    public List<GenericRuntimeRecordSummaryResponse> listRecords(
            String templateId,
            String workspaceId,
            String moduleInstanceId
    ) {
        return genericRecordRuntimeService.listRecords(templateId, workspaceId, moduleInstanceId);
    }

    @Override
    public GenericRuntimeRecordSummaryResponse getRecord(
            String templateId,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    ) {
        return genericRecordRuntimeService.getRecord(templateId, publicId, workspaceId, moduleInstanceId);
    }

    @Override
    public GenericRuntimeRecordSummaryResponse changeStatus(
            String templateId,
            String publicId,
            ChangeGenericRuntimeRecordStatusRequest request
    ) {
        return genericRecordRuntimeService.changeStatus(templateId, publicId, request);
    }

    @Override
    public GenericRuntimeRecordSummaryResponse updateRecord(
            String templateId,
            String publicId,
            UpdateGenericRuntimeRecordRequest request
    ) {
        return genericRecordRuntimeService.updateRecord(templateId, publicId, request);
    }

    @Override
    public List<GenericRuntimeTimelineItemResponse> getTimeline(
            String templateId,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    ) {
        return genericRecordRuntimeService.getTimeline(templateId, publicId, workspaceId, moduleInstanceId);
    }

    @Override
    public GenericRuntimeTimelineItemResponse addNote(
            String templateId,
            String publicId,
            CreateGenericRuntimeNoteRequest request
    ) {
        return genericRecordRuntimeService.addNote(templateId, publicId, request);
    }
}
