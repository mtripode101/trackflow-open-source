package com.trackflow.bff.config;

import com.trackflow.bff.api.ApiErrorResponse;
import com.trackflow.bff.api.ApiFieldErrorResponse;
import com.trackflow.bff.auth.application.AuthConflictException;
import com.trackflow.bff.auth.application.AuthenticationFailedException;
import com.trackflow.bff.runtime.application.RuntimeApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Converts common Spring MVC exceptions into a small JSON error payload.
 * Keeping this in the BFF helps the frontend show clearer feedback without
 * forcing product-facing concerns into the generic backend runtime.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthenticationFailed(AuthenticationFailedException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiErrorResponse(
                "unauthorized",
                exception.getMessage(),
                List.of()
        ));
    }

    @ExceptionHandler(AuthConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(AuthConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiErrorResponse(
                "conflict",
                exception.getMessage(),
                List.of()
        ));
    }


    @ExceptionHandler(HttpClientErrorException.NotFound.class)
    public ResponseEntity<ApiErrorResponse> handleBackendNotFound(HttpClientErrorException.NotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiErrorResponse(
                "not_found",
                "Resource not found.",
                List.of()
        ));
    }

    @ExceptionHandler(HttpClientErrorException.BadRequest.class)
    public ResponseEntity<ApiErrorResponse> handleBackendBadRequest(HttpClientErrorException.BadRequest exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiErrorResponse(
                "bad_request",
                "Template request was rejected by backend validation.",
                List.of()
        ));
    }

    @ExceptionHandler(HttpClientErrorException.Conflict.class)
    public ResponseEntity<ApiErrorResponse> handleBackendConflict(HttpClientErrorException.Conflict exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiErrorResponse(
                "conflict",
                "Template already exists or cannot be changed in the current lifecycle state.",
                List.of()
        ));
    }

    @ExceptionHandler(RuntimeApiException.class)
    public ResponseEntity<ApiErrorResponse> handleRuntimeApi(RuntimeApiException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiErrorResponse(
                exception.code(),
                exception.getMessage(),
                exception.fieldErrors()
        ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(new ApiErrorResponse(
                "bad_request",
                exception.getMessage(),
                List.of()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<ApiFieldErrorResponse> fieldErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toFieldError)
                .toList();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiErrorResponse(
                "validation_error",
                "The request contains invalid or missing fields.",
                fieldErrors
        ));
    }

    private ApiFieldErrorResponse toFieldError(FieldError fieldError) {
        return new ApiFieldErrorResponse(fieldError.getField(), fieldError.getDefaultMessage());
    }
}

