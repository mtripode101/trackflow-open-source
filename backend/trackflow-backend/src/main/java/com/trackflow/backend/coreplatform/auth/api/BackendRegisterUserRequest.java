package com.trackflow.backend.coreplatform.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Carries the minimum data needed to create one personal user account.
 */
public record BackendRegisterUserRequest(
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotBlank String displayName
) {
}
