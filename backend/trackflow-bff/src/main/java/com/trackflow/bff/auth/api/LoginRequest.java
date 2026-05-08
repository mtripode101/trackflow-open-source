package com.trackflow.bff.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Carries one frontend login request.
 */
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
