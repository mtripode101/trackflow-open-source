package com.trackflow.bff.runtime.application;

import java.util.List;

public record BackendRuntimeErrorResponse(
        String code,
        String message,
        List<BackendRuntimeFieldErrorResponse> fieldErrors
) {
}
