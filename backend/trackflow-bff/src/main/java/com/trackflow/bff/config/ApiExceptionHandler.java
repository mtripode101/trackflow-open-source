package com.trackflow.bff.config;

import com.trackflow.bff.api.ApiErrorResponse;
import com.trackflow.bff.api.ApiFieldErrorResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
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
