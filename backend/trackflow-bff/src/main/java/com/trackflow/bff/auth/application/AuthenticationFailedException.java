package com.trackflow.bff.auth.application;

/**
 * Signals a frontend-facing authentication failure without leaking backend details.
 */
public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException(String message) {
        super(message);
    }
}
