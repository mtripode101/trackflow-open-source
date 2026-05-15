package com.trackflow.backend.module.runtime.application;

import java.util.List;
import org.springframework.http.HttpStatus;

public class RuntimeApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<RuntimeFieldError> fieldErrors;

    public RuntimeApiException(HttpStatus status, String code, String message) {
        this(status, code, message, List.of());
    }

    public RuntimeApiException(
            HttpStatus status,
            String code,
            String message,
            List<RuntimeFieldError> fieldErrors
    ) {
        super(message);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors == null ? List.of() : List.copyOf(fieldErrors);
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public List<RuntimeFieldError> fieldErrors() {
        return fieldErrors;
    }
}
