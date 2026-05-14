package com.trackflow.bff.runtime.api;

import java.util.List;

public record RuntimeRecordListResponse(
        List<RuntimeRecordResponse> records
) {
}
