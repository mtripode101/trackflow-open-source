package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.TemplateDraftFieldResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftStatusResponse;
import com.trackflow.backend.module.runtime.api.TemplatePublicationResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationErrorResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationResultResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TemplatePublicationService {

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
    private final TemplateStatusRepository templateStatusRepository;
    private final TemplateDefinitionValidationService templateDefinitionValidationService;

    public TemplatePublicationService(
            TemplateDefinitionRepository templateDefinitionRepository,
            TemplateFieldRepository templateFieldRepository,
            TemplateStatusRepository templateStatusRepository,
            TemplateDefinitionValidationService templateDefinitionValidationService
    ) {
        this.templateDefinitionRepository = templateDefinitionRepository;
        this.templateFieldRepository = templateFieldRepository;
        this.templateStatusRepository = templateStatusRepository;
        this.templateDefinitionValidationService = templateDefinitionValidationService;
    }

    @Transactional(readOnly = true)
    public TemplateValidationResultResponse validateDraftForPublication(String templateId) {
        TemplateDefinitionEntity definition = loadTemplateDefinition(templateId);
        List<TemplateFieldEntity> fields = loadFields(definition.getId());
        List<TemplateStatusEntity> statuses = loadStatuses(definition.getId());

        return toValidationResponse(
                templateDefinitionValidationService.validateActivationResult(definition, fields, statuses)
        );
    }

    @Transactional
    public TemplatePublicationResponse publishDraft(String templateId) {
        TemplateDefinitionEntity definition = loadTemplateDefinition(templateId);
        List<TemplateFieldEntity> fields = loadFields(definition.getId());
        List<TemplateStatusEntity> statuses = loadStatuses(definition.getId());

        TemplateValidationResult validationResult =
                templateDefinitionValidationService.validateActivationResult(definition, fields, statuses);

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
                toTemplateResponse(activatedDefinition, fields, statuses)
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
            List<TemplateStatusEntity> statuses
    ) {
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
                                field.getDisplayOrder()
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
