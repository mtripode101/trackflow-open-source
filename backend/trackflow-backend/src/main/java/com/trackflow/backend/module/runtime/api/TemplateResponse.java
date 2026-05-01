package com.trackflow.backend.module.runtime.api;

import java.util.List;

/**
 * API DTO that makes the seeded template visible to BFF clients.
 */
public record TemplateResponse(
        String templateId,
        String name,
        String description,
        List<TemplateFieldResponse> fields,
        List<TemplateStatusResponse> statuses
) {
}
