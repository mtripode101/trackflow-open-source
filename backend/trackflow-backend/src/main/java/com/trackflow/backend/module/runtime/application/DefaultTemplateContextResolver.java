package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Provides the default MVP template context resolution.
 */
@Component
public class DefaultTemplateContextResolver implements TemplateContextResolver {

    private static final String DEFAULT_TEMPLATE_ID = "job-search";

    private final TemplateDefinitionRepository templateDefinitionRepository;

    public DefaultTemplateContextResolver(TemplateDefinitionRepository templateDefinitionRepository) {
        this.templateDefinitionRepository = templateDefinitionRepository;
    }

    @Override
    public TemplateRuntimeContext resolveRuntimeContext(String workspaceId, String moduleInstanceId, String recordType) {
        TemplateDefinitionEntity templateDefinition = templateDefinitionRepository
                .findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc(DEFAULT_TEMPLATE_ID)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Runtime template metadata is missing for template: " + DEFAULT_TEMPLATE_ID
                ));

        return new TemplateRuntimeContext(
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                templateDefinition.getRecordType(),
                templateDefinition.getInitialStatus()
        );
    }
}
