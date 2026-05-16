package com.trackflow.bff.runtime.api;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Public runtime record response exposed by the BFF.
 * Backend internal record ids are intentionally omitted; publicId is the safe client identifier.
 */
public record RuntimeRecordResponse(
        String publicId,
        String templateId,
        int templateVersion,
        String recordType,
        String status,
        String createdBy,
        String ownedBy,
        OffsetDateTime createdAt,
        Map<String, String> fieldValues
) {
}
