package com.trackflow.backend.coreplatform.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Carries one login attempt from the BFF to the backend credential service.
 */
public record BackendLoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
