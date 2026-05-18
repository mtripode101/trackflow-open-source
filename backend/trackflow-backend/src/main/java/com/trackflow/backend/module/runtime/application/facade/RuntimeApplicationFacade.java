package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.ChangeGenericRuntimeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeNoteRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordSummaryResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeTimelineItemResponse;
import com.trackflow.backend.module.runtime.api.UpdateGenericRuntimeRecordRequest;
import java.util.List;

/**
 * Runtime application boundary used by API adapters/controllers.
 *
 * <p>The facade interface is the contract controllers depend on. Implementations should remain thin
 * until real cross-service orchestration is required. This keeps the runtime API decoupled from
 * service implementation details without introducing a workflow engine, relationship engine, or
 * permissions model.</p>
 */
public interface RuntimeApplicationFacade {

    GenericRuntimeRecordResponse createRecord(String templateId, CreateGenericRuntimeRecordRequest request);

    List<GenericRuntimeRecordSummaryResponse> listRecords(String templateId, String workspaceId, String moduleInstanceId);

    GenericRuntimeRecordSummaryResponse getRecord(
            String templateId,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    );

    GenericRuntimeRecordSummaryResponse changeStatus(
            String templateId,
            String publicId,
            ChangeGenericRuntimeRecordStatusRequest request
    );

    GenericRuntimeRecordSummaryResponse updateRecord(
            String templateId,
            String publicId,
            UpdateGenericRuntimeRecordRequest request
    );

    List<GenericRuntimeTimelineItemResponse> getTimeline(
            String templateId,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    );

    GenericRuntimeTimelineItemResponse addNote(
            String templateId,
            String publicId,
            CreateGenericRuntimeNoteRequest request
    );
}
