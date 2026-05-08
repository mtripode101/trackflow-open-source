package com.trackflow.bff.auth.api;

/**
 * Returns the minimal bearer token payload that the frontend will need in Wave B.
 */
public record AuthTokenResponse(
        String accessToken,
        String tokenType,
        AuthUserResponse user
) {
}
