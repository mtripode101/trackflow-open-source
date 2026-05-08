package com.trackflow.bff.auth.api;

/**
 * Exposes the authenticated personal user identity to the frontend.
 */
public record AuthUserResponse(
        String userId,
        String email,
        String displayName
) {
}
