package com.trackflow.bff.auth.application;

/**
 * Signals a frontend-facing auth conflict such as duplicate email registration.
 */
public class AuthConflictException extends RuntimeException {

    public AuthConflictException(String message) {
        super(message);
    }
}
