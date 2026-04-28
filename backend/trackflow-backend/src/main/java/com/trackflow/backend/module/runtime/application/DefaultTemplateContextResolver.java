package com.trackflow.backend.module.runtime.application;

import org.springframework.stereotype.Component;

/**
 * Provides the default MVP template context resolution.
 */
@Component
public class DefaultTemplateContextResolver implements TemplateContextResolver {

    private static final String DEFAULT_TEMPLATE_ID = "tpl-job-search-v1";
    private static final String DEFAULT_RECORD_TYPE = "application";
    private static final String DEFAULT_INITIAL_STATUS = "saved";

    @Override
    public TemplateRuntimeContext resolveRuntimeContext(String workspaceId, String moduleInstanceId, String recordType) {
        return new TemplateRuntimeContext(DEFAULT_TEMPLATE_ID, DEFAULT_RECORD_TYPE, DEFAULT_INITIAL_STATUS);
    }
}
