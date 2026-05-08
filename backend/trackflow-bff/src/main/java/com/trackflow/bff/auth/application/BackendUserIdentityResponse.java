package com.trackflow.bff.auth.application;

import java.time.OffsetDateTime;

/**
 * Mirrors the user identity payload returned by the backend internal auth endpoints.
 */
public record BackendUserIdentityResponse(
        String userId,
        String email,
        String displayName,
        OffsetDateTime createdAt
) {
}
