package com.trackflow.bff.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Carries one frontend registration request.
 */
public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotBlank String displayName
) {
}
