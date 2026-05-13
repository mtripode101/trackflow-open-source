package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.CreateTemplateDraftFieldRequest;
import com.trackflow.backend.module.runtime.api.CreateTemplateDraftRequest;
import com.trackflow.backend.module.runtime.api.CreateTemplateDraftStatusRequest;
import com.trackflow.backend.module.runtime.api.TemplateDraftFieldResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftStatusResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TemplateDraftService {

    private static final int INITIAL_TEMPLATE_VERSION = 1;

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
    private final TemplateStatusRepository templateStatusRepository;
    private final TemplateDefinitionValidationService templateDefinitionValidationService;

    public TemplateDraftService(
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

    @Transactional
    public TemplateDraftResponse createDraft(CreateTemplateDraftRequest request) {
        String normalizedTemplateId = requireTemplateId(request.templateId());

        if (templateDefinitionRepository.existsByTemplateId(normalizedTemplateId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Template ID already exists and cannot be reused in this wave: " + normalizedTemplateId
            );
        }

        TemplateDefinitionEntity draftDefinition = new TemplateDefinitionEntity(
                "tpl-draft-" + UUID.randomUUID().toString().replace("-", ""),
                normalizedTemplateId,
                INITIAL_TEMPLATE_VERSION,
                request.name(),
                normalizeDescription(request.description()),
                request.recordType(),
                normalizeInitialStatus(request.initialStatus()),
                false,
                false,
                TemplateLifecycleStatus.DRAFT.value(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        List<TemplateFieldEntity> fields = mapDraftFields(draftDefinition.getId(), request.fields());
        List<TemplateStatusEntity> statuses = mapDraftStatuses(draftDefinition.getId(), request.statuses());

        try {
            templateDefinitionValidationService.validateDraft(draftDefinition, fields, statuses);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        templateDefinitionRepository.save(draftDefinition);
        templateFieldRepository.saveAll(fields);
        templateStatusRepository.saveAll(statuses);

        return toDraftResponse(draftDefinition, fields, statuses);
    }

    @Transactional(readOnly = true)
    public TemplateDraftResponse getDraft(String templateId) {
        TemplateDefinitionEntity definition = templateDefinitionRepository
                .findFirstByTemplateIdAndLifecycleStatusOrderByTemplateVersionDesc(
                        requireTemplateId(templateId),
                        TemplateLifecycleStatus.DRAFT.value()
                )
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft template not found: " + templateId));

        List<TemplateFieldEntity> fields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(definition.getId());
        List<TemplateStatusEntity> statuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(definition.getId());

        try {
            templateDefinitionValidationService.validateDraft(definition, fields, statuses);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Persisted draft template metadata is invalid for template: " + definition.getTemplateId(),
                    exception
            );
        }

        return toDraftResponse(definition, fields, statuses);
    }

    @Transactional
    public TemplateDraftResponse updateDraft(String templateId, CreateTemplateDraftRequest request) {
        String normalizedTemplateId = requireTemplateId(templateId);
        TemplateDefinitionEntity existingDefinition = templateDefinitionRepository
                .findFirstByTemplateIdOrderByTemplateVersionDesc(normalizedTemplateId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId));

        try {
            templateDefinitionValidationService.assertMutable(existingDefinition);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }

        String requestTemplateId = requireTemplateId(request.templateId());
        if (!normalizedTemplateId.equals(requestTemplateId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Template ID cannot be changed in this wave."
            );
        }

        TemplateDefinitionEntity updatedDefinition = new TemplateDefinitionEntity(
                existingDefinition.getId(),
                existingDefinition.getTemplateId(),
                existingDefinition.getTemplateVersion(),
                request.name(),
                normalizeDescription(request.description()),
                request.recordType(),
                normalizeInitialStatus(request.initialStatus()),
                existingDefinition.isSystemDefined(),
                false,
                TemplateLifecycleStatus.DRAFT.value(),
                existingDefinition.getCreatedAt(),
                LocalDateTime.now()
        );

        List<TemplateFieldEntity> fields = mapDraftFields(updatedDefinition.getId(), request.fields());
        List<TemplateStatusEntity> statuses = mapDraftStatuses(updatedDefinition.getId(), request.statuses());

        try {
            templateDefinitionValidationService.validateDraft(updatedDefinition, fields, statuses);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        templateDefinitionRepository.save(updatedDefinition);
        templateFieldRepository.deleteByTemplateDefinitionId(updatedDefinition.getId());
        templateFieldRepository.flush();
        templateStatusRepository.deleteByTemplateDefinitionId(updatedDefinition.getId());
        templateStatusRepository.flush();
        templateFieldRepository.saveAll(fields);
        templateStatusRepository.saveAll(statuses);

        return toDraftResponse(updatedDefinition, fields, statuses);
    }

    private String requireTemplateId(String templateId) {
        if (templateId == null || templateId.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "templateId is required.");
        }

        return templateId.trim();
    }

    private String normalizeDescription(String description) {
        return description == null ? "" : description.trim();
    }

    private String normalizeInitialStatus(String initialStatus) {
        return initialStatus == null ? "" : initialStatus.trim();
    }

    private List<TemplateFieldEntity> mapDraftFields(String templateDefinitionId, List<CreateTemplateDraftFieldRequest> fields) {
        if (fields == null) {
            return List.of();
        }

        return fields.stream()
                .map(field -> new TemplateFieldEntity(
                        "tfd-" + UUID.randomUUID().toString().replace("-", ""),
                        templateDefinitionId,
                        field.fieldKey(),
                        field.label(),
                        field.fieldType(),
                        field.required(),
                        field.displayOrder()
                ))
                .toList();
    }

    private List<TemplateStatusEntity> mapDraftStatuses(String templateDefinitionId, List<CreateTemplateDraftStatusRequest> statuses) {
        if (statuses == null) {
            return List.of();
        }

        return statuses.stream()
                .map(status -> new TemplateStatusEntity(
                        "tst-" + UUID.randomUUID().toString().replace("-", ""),
                        templateDefinitionId,
                        status.statusValue(),
                        status.label(),
                        status.displayOrder()
                ))
                .toList();
    }

    private TemplateDraftResponse toDraftResponse(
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
