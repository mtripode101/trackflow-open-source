package com.trackflow.backend.coreplatform.auth.api;

import java.time.OffsetDateTime;

/**
 * Returns the persisted user identity without exposing credential details.
 */
public record BackendUserIdentityResponse(
        String userId,
        String email,
        String displayName,
        OffsetDateTime createdAt
) {
}
