package com.trackflow.backend.module.runtime.application;

import org.springframework.stereotype.Component;

/**
 * Provides the default MVP template context resolution.
 */
@Component
public class DefaultTemplateContextResolver implements TemplateContextResolver {

    private static final String DEFAULT_TEMPLATE_ID = "tpl-job-search-v1";

    @Override
    public String resolveTemplateId(String workspaceId, String moduleInstanceId, String recordType) {
        return DEFAULT_TEMPLATE_ID;
    }
}
