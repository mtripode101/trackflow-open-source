package com.trackflow.backend.module.runtime.api;

import java.util.List;

public record RuntimeApiErrorResponse(
        String code,
        String message,
        List<RuntimeApiFieldErrorResponse> fieldErrors
) {
}
