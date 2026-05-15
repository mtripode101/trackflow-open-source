package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.TemplateDraftFieldResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftFieldOptionResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftStatusResponse;
import com.trackflow.backend.module.runtime.api.TemplatePublicationResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationErrorResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationResultResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TemplatePublicationService {

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
    private final TemplateFieldOptionRepository templateFieldOptionRepository;
    private final TemplateStatusRepository templateStatusRepository;
    private final TemplateDefinitionValidationService templateDefinitionValidationService;

    public TemplatePublicationService(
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

    @Transactional(readOnly = true)
    public TemplateValidationResultResponse validateDraftForPublication(String templateId) {
        TemplateDefinitionEntity definition = loadTemplateDefinition(templateId);
        List<TemplateFieldEntity> fields = loadFields(definition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(fields);
        List<TemplateStatusEntity> statuses = loadStatuses(definition.getId());

        return toValidationResponse(
                templateDefinitionValidationService.validateActivationResult(definition, fields, statuses, fieldOptions)
        );
    }

    @Transactional
    public TemplatePublicationResponse publishDraft(String templateId) {
        TemplateDefinitionEntity definition = loadTemplateDefinition(templateId);
        List<TemplateFieldEntity> fields = loadFields(definition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(fields);
        List<TemplateStatusEntity> statuses = loadStatuses(definition.getId());

        TemplateValidationResult validationResult =
                templateDefinitionValidationService.validateActivationResult(definition, fields, statuses, fieldOptions);

        if (!validationResult.valid()) {
            return new TemplatePublicationResponse(
                    false,
                    toValidationResponse(validationResult),
                    null
            );
        }

        TemplateDefinitionEntity activatedDefinition = new TemplateDefinitionEntity(
                definition.getId(),
                definition.getTemplateId(),
                definition.getTemplateVersion(),
                definition.getName(),
                definition.getDescription(),
                definition.getRecordType(),
                definition.getInitialStatus(),
                definition.isSystemDefined(),
                true,
                TemplateLifecycleStatus.ACTIVE.value(),
                definition.getCreatedAt(),
                LocalDateTime.now()
        );

        templateDefinitionRepository.save(activatedDefinition);

        return new TemplatePublicationResponse(
                true,
                toValidationResponse(validationResult),
                toTemplateResponse(activatedDefinition, fields, fieldOptions, statuses)
        );
    }

    private TemplateDefinitionEntity loadTemplateDefinition(String templateId) {
        return templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc(requireTemplateId(templateId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId));
    }

    private List<TemplateFieldEntity> loadFields(String templateDefinitionId) {
        return templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinitionId);
    }

    private List<TemplateStatusEntity> loadStatuses(String templateDefinitionId) {
        return templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinitionId);
    }

    private List<TemplateFieldOptionEntity> loadFieldOptions(List<TemplateFieldEntity> fields) {
        if (fields.isEmpty()) {
            return List.of();
        }

        return templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(
                fields.stream().map(TemplateFieldEntity::getId).toList()
        );
    }

    private String requireTemplateId(String templateId) {
        if (templateId == null || templateId.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "templateId is required.");
        }

        return templateId.trim();
    }

    private TemplateValidationResultResponse toValidationResponse(TemplateValidationResult result) {
        return new TemplateValidationResultResponse(
                result.valid(),
                result.errors().stream()
                        .map(error -> new TemplateValidationErrorResponse(
                                error.code(),
                                error.field(),
                                error.message()
                        ))
                        .toList()
        );
    }

    private TemplateDraftResponse toTemplateResponse(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateFieldOptionEntity> fieldOptions,
            List<TemplateStatusEntity> statuses
    ) {
        Map<String, List<TemplateFieldOptionEntity>> optionsByFieldId = new LinkedHashMap<>();
        for (TemplateFieldOptionEntity option : fieldOptions) {
            optionsByFieldId.computeIfAbsent(option.getTemplateFieldId(), ignored -> new java.util.ArrayList<>()).add(option);
        }

        return new TemplateDraftResponse(
                definition.getTemplateId(),
                definition.getTemplateVersion(),
                definition.getLifecycleStatus(),
                definition.getName(),
                definition.getDescription(),
                definition.getRecordType(),
                definition.getInitialStatus(),
                fields.stream()
                        .map(field -> new TemplateDraftFieldResponse(
                                field.getFieldKey(),
                                field.getLabel(),
                                field.getFieldType(),
                                field.isRequired(),
                                field.getDisplayOrder(),
                                optionsByFieldId.getOrDefault(field.getId(), List.of()).stream()
                                        .map(option -> new TemplateDraftFieldOptionResponse(
                                                option.getOptionValue(),
                                                option.getLabel(),
                                                option.getDisplayOrder()
                                        ))
                                        .toList()
                        ))
                        .toList(),
                statuses.stream()
                        .map(status -> new TemplateDraftStatusResponse(
                                status.getStatusValue(),
                                status.getLabel(),
                                status.getDisplayOrder()
                        ))
                        .toList()
        );
    }
}
