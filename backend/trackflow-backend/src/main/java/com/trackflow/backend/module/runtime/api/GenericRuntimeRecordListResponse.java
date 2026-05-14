package com.trackflow.backend.module.runtime.api;

import java.util.List;

public record GenericRuntimeRecordListResponse(
        List<GenericRuntimeRecordSummaryResponse> records
) {
}
