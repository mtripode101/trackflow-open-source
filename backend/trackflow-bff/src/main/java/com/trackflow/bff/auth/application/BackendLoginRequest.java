package com.trackflow.bff.auth.application;

/**
 * Mirrors the minimal internal backend login request used by the BFF.
 */
public record BackendLoginRequest(
        String email,
        String password
) {
}
