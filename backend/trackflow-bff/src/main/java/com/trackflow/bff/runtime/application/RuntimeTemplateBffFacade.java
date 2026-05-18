package com.trackflow.bff.runtime.application;

import com.trackflow.bff.runtime.api.ChangeRuntimeRecordStatusRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeNoteRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineItemResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineResponse;
import com.trackflow.bff.runtime.api.UpdateRuntimeRecordRequest;

/**
 * Frontend-facing runtime application boundary for the BFF.
 *
 * <p>This facade is intentionally lightweight. It provides a stable controller-facing
 * contract while the existing BFF service remains responsible for backend API calls,
 * authenticated runtime context propagation, and response mapping.</p>
 *
 * <p>Do not add workflow, relationship, permissions, or persistence behavior here.</p>
 */
public interface RuntimeTemplateBffFacade {

    RuntimeRecordListResponse listRecords(String templateId);

    RuntimeRecordResponse getRecord(String templateId, String publicId);

    RuntimeRecordResponse createRecord(String templateId, CreateRuntimeRecordRequest request);

    RuntimeRecordResponse changeStatus(
            String templateId,
            String publicId,
            ChangeRuntimeRecordStatusRequest request
    );

    RuntimeRecordResponse updateRecord(
            String templateId,
            String publicId,
            UpdateRuntimeRecordRequest request
    );

    RuntimeTimelineResponse getTimeline(String templateId, String publicId);

    RuntimeTimelineItemResponse addNote(
            String templateId,
            String publicId,
            CreateRuntimeNoteRequest request
    );
}
