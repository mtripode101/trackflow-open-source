package com.trackflow.bff.runtime.application;

import java.util.List;

public record BackendRuntimeRecordListResponse(
        List<BackendRuntimeRecordSummaryResponse> records
) {
}
