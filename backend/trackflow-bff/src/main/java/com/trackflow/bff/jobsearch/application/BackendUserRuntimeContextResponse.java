package com.trackflow.bff.jobsearch.application;

import java.time.OffsetDateTime;

/**
 * Mirrors the runtime context payload returned by the backend internal auth endpoints.
 */
public record BackendUserRuntimeContextResponse(
        String userId,
        String workspaceId,
        String moduleInstanceId,
        String templateId,
        OffsetDateTime createdAt
) {
}
