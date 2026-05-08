package com.trackflow.bff.auth.application;

/**
 * Mirrors the minimal internal backend registration request used by the BFF.
 */
public record BackendRegisterUserRequest(
        String email,
        String password,
        String displayName
) {
}
