package com.trackflow.backend.module.runtime.application;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Provides the default MVP template context resolution.
 */
@Component
public class DefaultTemplateContextResolver implements TemplateContextResolver {

    private static final String DEFAULT_TEMPLATE_ID = "job-search";

    private final TemplateMetadataService templateMetadataService;

    public DefaultTemplateContextResolver(TemplateMetadataService templateMetadataService) {
        this.templateMetadataService = templateMetadataService;
    }

    @Override
    public TemplateRuntimeContext resolveRuntimeContext(String workspaceId, String moduleInstanceId, String recordType) {
        try {
            return resolveRuntimeContext(workspaceId, moduleInstanceId, recordType, DEFAULT_TEMPLATE_ID);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Runtime template metadata is missing for template: " + DEFAULT_TEMPLATE_ID,
                        exception
                );
            }
            throw exception;
        }
    }

    @Override
    public TemplateRuntimeContext resolveRuntimeContext(
            String workspaceId,
            String moduleInstanceId,
            String recordType,
            String templateId
    ) {
        TemplateRuntimeContext runtimeContext = templateMetadataService.getRuntimeContext(templateId);

        if (!runtimeContext.recordType().equals(recordType)) {
            throw new IllegalArgumentException(
                    "Resolved template record type does not match the requested runtime record type."
            );
        }

        return runtimeContext;
    }
}
