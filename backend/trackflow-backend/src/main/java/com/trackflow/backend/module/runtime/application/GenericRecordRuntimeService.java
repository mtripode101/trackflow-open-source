package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;

public interface GenericRecordRuntimeService {

    GenericRuntimeRecordResponse createRecord(String templateId, CreateGenericRuntimeRecordRequest request);
}
