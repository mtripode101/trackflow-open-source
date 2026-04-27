package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import java.util.List;

/**
 * Lists generic runtime records for one module instance and record type.
 */
public interface RecordQueryService {

    List<RecordListItemResponse> listRecords(String workspaceId, String moduleInstanceId, String recordType);
}
