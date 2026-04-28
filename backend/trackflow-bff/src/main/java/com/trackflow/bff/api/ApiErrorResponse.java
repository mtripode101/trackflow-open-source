package com.trackflow.bff.api;

import java.util.List;

/**
 * Defines a small and stable JSON error shape for the frontend.
 * The BFF is the product-facing edge, so returning predictable error payloads
 * here makes the React UI easier to harden without changing backend runtime contracts.
 *
 * @param code the short error code
 * @param message the main user-facing error message
 * @param fieldErrors optional validation field details
 */
public record ApiErrorResponse(
        String code,
        String message,
        List<ApiFieldErrorResponse> fieldErrors
) {
}
