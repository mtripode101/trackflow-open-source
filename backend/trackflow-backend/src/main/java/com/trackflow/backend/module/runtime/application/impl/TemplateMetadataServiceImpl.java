package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.module.runtime.application.TemplateFieldMetadata;
import com.trackflow.backend.module.runtime.application.TemplateLifecycleStatus;
import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateDefinitionValidationService;
import com.trackflow.backend.module.runtime.application.TemplateRuntimeContext;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import com.trackflow.backend.module.runtime.application.TemplateFieldOptionMetadata;
import com.trackflow.backend.module.runtime.application.TemplateStatusMetadata;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final TemplateFieldOptionRepository templateFieldOptionRepository;
    private final TemplateStatusRepository templateStatusRepository;
    private final TemplateDefinitionValidationService templateDefinitionValidationService;

    public TemplateMetadataServiceImpl(
            TemplateDefinitionRepository templateDefinitionRepository,
            TemplateFieldRepository templateFieldRepository,
            TemplateFieldOptionRepository templateFieldOptionRepository,
            TemplateStatusRepository templateStatusRepository,
            TemplateDefinitionValidationService templateDefinitionValidationService
    ) {
        this.templateDefinitionRepository = templateDefinitionRepository;
        this.templateFieldRepository = templateFieldRepository;
        this.templateFieldOptionRepository = templateFieldOptionRepository;
        this.templateStatusRepository = templateStatusRepository;
        this.templateDefinitionValidationService = templateDefinitionValidationService;
    }

    @Override
    public TemplateMetadata getTemplate(String templateId) {
        PersistedTemplateDefinition persistedTemplate = loadValidatedActiveTemplateDefinition(templateId);
        Map<String, List<TemplateFieldOptionEntity>> optionsByFieldId = mapOptionsByFieldId(persistedTemplate.fieldOptions());

        List<TemplateFieldMetadata> fields = persistedTemplate.fields().stream()
                .map(field -> new TemplateFieldMetadata(
                        field.getFieldKey(),
                        field.getLabel(),
                        field.getFieldType(),
                        field.isRequired(),
                        optionsByFieldId.getOrDefault(field.getId(), List.of()).stream()
                                .map(option -> new TemplateFieldOptionMetadata(option.getOptionValue(), option.getLabel()))
                                .toList()
                ))
                .toList();

        List<TemplateStatusMetadata> statuses = persistedTemplate.statuses().stream()
                .map(status -> new TemplateStatusMetadata(status.getStatusValue(), status.getLabel()))
                .toList();

        return new TemplateMetadata(
                persistedTemplate.definition().getTemplateId(),
                persistedTemplate.definition().getTemplateVersion(),
                persistedTemplate.definition().getName(),
                persistedTemplate.definition().getDescription(),
                fields,
                statuses
        );
    }

    @Override
    public List<TemplateSummary> listActiveTemplates() {
        return templateDefinitionRepository
                .findByLifecycleStatusAndActiveTrueOrderByNameAscTemplateVersionAsc(TemplateLifecycleStatus.ACTIVE.value())
                .stream()
                .map(templateDefinition -> {
                    validateActiveTemplateDefinition(templateDefinition);

                    return new TemplateSummary(
                            templateDefinition.getTemplateId(),
                            templateDefinition.getTemplateVersion(),
                            templateDefinition.getName(),
                            templateDefinition.getDescription()
                    );
                })
                .toList();
    }

    @Override
    public TemplateRuntimeContext getRuntimeContext(String templateId) {
        PersistedTemplateDefinition persistedTemplate = loadValidatedActiveTemplateDefinition(templateId);

        return new TemplateRuntimeContext(
                persistedTemplate.definition().getTemplateId(),
                persistedTemplate.definition().getTemplateVersion(),
                persistedTemplate.definition().getRecordType(),
                persistedTemplate.definition().getInitialStatus()
        );
    }

    private PersistedTemplateDefinition loadValidatedActiveTemplateDefinition(String templateId) {
        TemplateDefinitionEntity templateDefinition = templateDefinitionRepository
                .findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                        templateId,
                        TemplateLifecycleStatus.ACTIVE.value()
                )
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId));

        List<TemplateFieldEntity> fields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(fields);
        List<TemplateStatusEntity> statuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validateTemplateDefinition(templateDefinition, fields, statuses, fieldOptions);

        return new PersistedTemplateDefinition(templateDefinition, fields, fieldOptions, statuses);
    }

    private void validateActiveTemplateDefinition(TemplateDefinitionEntity templateDefinition) {
        List<TemplateFieldEntity> fields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(fields);
        List<TemplateStatusEntity> statuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validateTemplateDefinition(templateDefinition, fields, statuses, fieldOptions);
    }

    private void validateTemplateDefinition(
            TemplateDefinitionEntity templateDefinition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        try {
            templateDefinitionValidationService.validate(templateDefinition, fields, statuses, fieldOptions);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Persisted template metadata is invalid for template: " + templateDefinition.getTemplateId(),
                    exception
            );
        }
    }

    private List<TemplateFieldOptionEntity> loadFieldOptions(List<TemplateFieldEntity> fields) {
        if (fields.isEmpty()) {
            return List.of();
        }

        return templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(
                fields.stream().map(TemplateFieldEntity::getId).toList()
        );
    }

    private Map<String, List<TemplateFieldOptionEntity>> mapOptionsByFieldId(List<TemplateFieldOptionEntity> fieldOptions) {
        if (fieldOptions.isEmpty()) {
            return Map.of();
        }

        Map<String, List<TemplateFieldOptionEntity>> optionsByFieldId = new LinkedHashMap<>();
        for (TemplateFieldOptionEntity option : fieldOptions) {
            optionsByFieldId.computeIfAbsent(option.getTemplateFieldId(), ignored -> new java.util.ArrayList<>())
                    .add(option);
        }
        return optionsByFieldId;
    }

    private record PersistedTemplateDefinition(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateFieldOptionEntity> fieldOptions,
            List<TemplateStatusEntity> statuses
    ) {
    }
}
