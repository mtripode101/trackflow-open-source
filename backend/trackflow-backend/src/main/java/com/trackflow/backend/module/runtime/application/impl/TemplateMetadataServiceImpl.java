package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.module.runtime.application.TemplateFieldMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateRuntimeContext;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import com.trackflow.backend.module.runtime.application.TemplateStatusMetadata;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Loads seeded template metadata from persistence so runtime services can stay
 * contract-stable while the storage moves out of hardcoded in-memory state.
 */
@Service
public class TemplateMetadataServiceImpl implements TemplateMetadataService {

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
    private final TemplateStatusRepository templateStatusRepository;

    public TemplateMetadataServiceImpl(
            TemplateDefinitionRepository templateDefinitionRepository,
            TemplateFieldRepository templateFieldRepository,
            TemplateStatusRepository templateStatusRepository
    ) {
        this.templateDefinitionRepository = templateDefinitionRepository;
        this.templateFieldRepository = templateFieldRepository;
        this.templateStatusRepository = templateStatusRepository;
    }

    @Override
    public TemplateMetadata getTemplate(String templateId) {
        TemplateDefinitionEntity templateDefinition = loadActiveTemplateDefinition(templateId);

        List<TemplateFieldMetadata> fields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId())
                .stream()
                .map(field -> new TemplateFieldMetadata(
                        field.getFieldKey(),
                        field.getLabel(),
                        field.getFieldType(),
                        field.isRequired()
                ))
                .toList();

        List<TemplateStatusMetadata> statuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId())
                .stream()
                .map(status -> new TemplateStatusMetadata(status.getStatusValue(), status.getLabel()))
                .toList();

        return new TemplateMetadata(
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                templateDefinition.getName(),
                templateDefinition.getDescription(),
                fields,
                statuses
        );
    }

    @Override
    public List<TemplateSummary> listActiveTemplates() {
        return templateDefinitionRepository.findByActiveTrueOrderByNameAscTemplateVersionAsc()
                .stream()
                .map(templateDefinition -> new TemplateSummary(
                        templateDefinition.getTemplateId(),
                        templateDefinition.getTemplateVersion(),
                        templateDefinition.getName(),
                        templateDefinition.getDescription()
                ))
                .toList();
    }

    @Override
    public TemplateRuntimeContext getRuntimeContext(String templateId) {
        TemplateDefinitionEntity templateDefinition = loadActiveTemplateDefinition(templateId);

        return new TemplateRuntimeContext(
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                templateDefinition.getRecordType(),
                templateDefinition.getInitialStatus()
        );
    }

    private TemplateDefinitionEntity loadActiveTemplateDefinition(String templateId) {
        return templateDefinitionRepository
                .findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc(templateId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId));
    }
}
