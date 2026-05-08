package com.trackflow.backend.coreplatform.auth.api;

import java.time.OffsetDateTime;

/**
 * Returns the runtime scope that one authenticated user should use for one template.
 */
public record BackendUserRuntimeContextResponse(
        String userId,
        String workspaceId,
        String moduleInstanceId,
        String templateId,
        OffsetDateTime createdAt
) {
}
