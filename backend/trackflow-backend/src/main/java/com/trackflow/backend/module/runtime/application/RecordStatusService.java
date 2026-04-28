package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.ChangeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.RecordStatusResponse;

/**
 * Changes the status of generic runtime records.
 */
public interface RecordStatusService {

    RecordStatusResponse changeStatus(String recordId, ChangeRecordStatusRequest request);
}
