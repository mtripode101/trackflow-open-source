package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.RuntimeApiException;
import com.trackflow.backend.module.runtime.application.RuntimeFieldError;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = RuntimeTemplateController.class)
public class RuntimeApiExceptionHandler {

    @ExceptionHandler(RuntimeApiException.class)
    public ResponseEntity<RuntimeApiErrorResponse> handleRuntimeApi(RuntimeApiException exception) {
        return ResponseEntity.status(exception.status()).body(new RuntimeApiErrorResponse(
                exception.code(),
                exception.getMessage(),
                exception.fieldErrors().stream().map(this::toFieldError).toList()
        ));
    }

    private RuntimeApiFieldErrorResponse toFieldError(RuntimeFieldError fieldError) {
        return new RuntimeApiFieldErrorResponse(fieldError.field(), fieldError.message());
    }
}
