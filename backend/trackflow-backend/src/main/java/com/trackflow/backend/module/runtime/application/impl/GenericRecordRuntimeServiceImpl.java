package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordSummaryResponse;
import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import com.trackflow.backend.module.runtime.application.RuntimeApiException;
import com.trackflow.backend.module.runtime.application.RuntimeFieldError;
import com.trackflow.backend.module.runtime.application.TemplateDefinitionValidationService;
import com.trackflow.backend.module.runtime.application.TemplateLifecycleStatus;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class GenericRecordRuntimeServiceImpl implements GenericRecordRuntimeService {

    private static final String SOURCE_SERVICE = "trackflow-backend";

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
    private final TemplateFieldOptionRepository templateFieldOptionRepository;
    private final TemplateStatusRepository templateStatusRepository;
    private final TemplateDefinitionValidationService templateDefinitionValidationService;
    private final RecordRepository recordRepository;
    private final RecordFieldValueRepository recordFieldValueRepository;
    private final RecordStatusRepository recordStatusRepository;
    private final AuditLogRepository auditLogRepository;
    private final EventPublisher eventPublisher;

    public GenericRecordRuntimeServiceImpl(
            TemplateDefinitionRepository templateDefinitionRepository,
            TemplateFieldRepository templateFieldRepository,
            TemplateFieldOptionRepository templateFieldOptionRepository,
            TemplateStatusRepository templateStatusRepository,
            TemplateDefinitionValidationService templateDefinitionValidationService,
            RecordRepository recordRepository,
            RecordFieldValueRepository recordFieldValueRepository,
            RecordStatusRepository recordStatusRepository,
            AuditLogRepository auditLogRepository,
            EventPublisher eventPublisher
    ) {
        this.templateDefinitionRepository = templateDefinitionRepository;
        this.templateFieldRepository = templateFieldRepository;
        this.templateFieldOptionRepository = templateFieldOptionRepository;
        this.templateStatusRepository = templateStatusRepository;
        this.templateDefinitionValidationService = templateDefinitionValidationService;
        this.recordRepository = recordRepository;
        this.recordFieldValueRepository = recordFieldValueRepository;
        this.recordStatusRepository = recordStatusRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public GenericRuntimeRecordResponse createRecord(String templateId, CreateGenericRuntimeRecordRequest request) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        Map<String, List<TemplateFieldOptionEntity>> selectOptionsByFieldKey = loadOptionsByFieldKey(templateFields);
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses, flattenOptions(selectOptionsByFieldKey));

        Map<String, String> normalizedFieldValues = validateAndNormalizeFieldValues(
                request == null ? Map.of() : request.fieldValues(),
                templateFields,
                selectOptionsByFieldKey
        );
        String workspaceId = requireNonBlank(request == null ? null : request.workspaceId(), "workspaceId is required.");
        String moduleInstanceId = requireNonBlank(
                request == null ? null : request.moduleInstanceId(),
                "moduleInstanceId is required."
        );
        String actorId = requireNonBlank(request == null ? null : request.actorId(), "actorId is required.");

        OffsetDateTime now = OffsetDateTime.now();
        String recordId = UUID.randomUUID().toString();
        String publicId = "REC-" + Math.abs(UUID.randomUUID().hashCode());
        String correlationId = "corr-" + recordId;
        String title = buildTitle(templateDefinition, normalizedFieldValues);

        RecordEntity record = new RecordEntity(
                recordId,
                workspaceId,
                moduleInstanceId,
                templateDefinition.getRecordType(),
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                publicId,
                title,
                false,
                now,
                now,
                null
        );
        recordRepository.save(record);

        for (Map.Entry<String, String> fieldValue : normalizedFieldValues.entrySet()) {
            recordFieldValueRepository.save(new RecordFieldValueEntity(
                    UUID.randomUUID().toString(),
                    recordId,
                    fieldValue.getKey(),
                    fieldValue.getValue(),
                    now
            ));
        }

        recordStatusRepository.save(new RecordStatusEntity(
                UUID.randomUUID().toString(),
                recordId,
                templateDefinition.getInitialStatus(),
                now,
                actorId
        ));

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                workspaceId,
                moduleInstanceId,
                recordId,
                "runtime.record_created",
                actorId,
                correlationId,
                "Runtime record created from template " + templateDefinition.getTemplateId() + ".",
                now
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", publicId);
        payload.put("title", title);
        payload.put("templateVersion", templateDefinition.getTemplateVersion());
        payload.put("initialStatus", templateDefinition.getInitialStatus());
        payload.put("fieldValues", normalizedFieldValues);

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "runtime.record_created",
                1,
                now,
                SOURCE_SERVICE,
                workspaceId,
                moduleInstanceId,
                recordId,
                templateDefinition.getRecordType(),
                correlationId,
                "cmd-" + recordId,
                templateDefinition.getTemplateId(),
                actorId,
                payload
        ));

        return new GenericRuntimeRecordResponse(
                recordId,
                publicId,
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                templateDefinition.getRecordType(),
                templateDefinition.getInitialStatus(),
                now,
                normalizedFieldValues
        );
    }

    @Override
    public List<GenericRuntimeRecordSummaryResponse> listRecords(
            String templateId,
            String workspaceId,
            String moduleInstanceId
    ) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(templateFields);
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses, fieldOptions);

        String resolvedWorkspaceId = requireNonBlank(workspaceId, "workspaceId is required.");
        String resolvedModuleInstanceId = requireNonBlank(moduleInstanceId, "moduleInstanceId is required.");

        List<RecordEntity> records = recordRepository
                .findByWorkspaceIdAndModuleInstanceIdAndRecordTypeAndDeletedFalseOrderByCreatedAtDesc(
                        resolvedWorkspaceId,
                        resolvedModuleInstanceId,
                        templateDefinition.getRecordType()
                );

        if (records.isEmpty()) {
            return List.of();
        }

        List<String> recordIds = records.stream()
                .map(RecordEntity::getId)
                .toList();

        Map<String, Map<String, String>> fieldValuesByRecordId = recordFieldValueRepository.findByRecordIdIn(recordIds)
                .stream()
                .collect(Collectors.groupingBy(
                        RecordFieldValueEntity::getRecordId,
                        LinkedHashMap::new,
                        Collectors.toMap(
                                RecordFieldValueEntity::getFieldName,
                                RecordFieldValueEntity::getFieldValue,
                                (first, second) -> first,
                                LinkedHashMap::new
                        )
                ));

        Map<String, String> latestStatusesByRecordId = new LinkedHashMap<>();
        for (RecordStatusEntity status : recordStatusRepository.findByRecordIdInOrderByChangedAtDesc(recordIds)) {
            latestStatusesByRecordId.putIfAbsent(status.getRecordId(), status.getStatus());
        }

        return records.stream()
                .map(record -> new GenericRuntimeRecordSummaryResponse(
                        record.getPublicId(),
                        Objects.requireNonNullElse(record.getTemplateId(), templateDefinition.getTemplateId()),
                        Objects.requireNonNullElse(record.getTemplateVersion(), templateDefinition.getTemplateVersion()),
                        record.getRecordType(),
                        latestStatusesByRecordId.getOrDefault(record.getId(), templateDefinition.getInitialStatus()),
                        record.getCreatedAt(),
                        fieldValuesByRecordId.getOrDefault(record.getId(), Map.of())
                ))
                .toList();
    }

    @Override
    public GenericRuntimeRecordSummaryResponse getRecord(
            String templateId,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    ) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(templateFields);
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses, fieldOptions);

        if (publicId == null || publicId.isBlank()) {
            throw badRequest("runtime_request_invalid", "publicId is required.", "publicId", "publicId is required.");
        }

        String resolvedWorkspaceId = requireNonBlank(workspaceId, "workspaceId is required.");
        String resolvedModuleInstanceId = requireNonBlank(moduleInstanceId, "moduleInstanceId is required.");

        RecordEntity record = recordRepository
                .findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                        resolvedWorkspaceId,
                        resolvedModuleInstanceId,
                        templateDefinition.getTemplateId(),
                        publicId.trim()
                )
                .orElseThrow(() -> new RuntimeApiException(
                        HttpStatus.NOT_FOUND,
                        "runtime_record_not_found",
                        "Runtime record not found."
                ));

        Map<String, String> fieldValues = recordFieldValueRepository.findByRecordIdIn(List.of(record.getId()))
                .stream()
                .collect(Collectors.toMap(
                        RecordFieldValueEntity::getFieldName,
                        RecordFieldValueEntity::getFieldValue,
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        String status = recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc(record.getId())
                .map(RecordStatusEntity::getStatus)
                .orElse(templateDefinition.getInitialStatus());

        return new GenericRuntimeRecordSummaryResponse(
                record.getPublicId(),
                Objects.requireNonNullElse(record.getTemplateId(), templateDefinition.getTemplateId()),
                Objects.requireNonNullElse(record.getTemplateVersion(), templateDefinition.getTemplateVersion()),
                record.getRecordType(),
                status,
                record.getCreatedAt(),
                fieldValues
        );
    }

    private TemplateDefinitionEntity loadActiveRuntimeTemplate(String templateId) {
        if (templateId == null || templateId.isBlank()) {
            throw badRequest("runtime_request_invalid", "templateId is required.", "templateId", "templateId is required.");
        }

        TemplateDefinitionEntity templateDefinition = templateDefinitionRepository
                .findFirstByTemplateIdOrderByTemplateVersionDesc(templateId.trim())
                .orElseThrow(() -> new RuntimeApiException(HttpStatus.NOT_FOUND, "template_not_found", "Template not found."));

        TemplateLifecycleStatus lifecycleStatus =
                TemplateLifecycleStatus.fromPersistenceValue(templateDefinition.getLifecycleStatus());

        if (lifecycleStatus != TemplateLifecycleStatus.ACTIVE || !templateDefinition.isActive()) {
            throw new RuntimeApiException(
                    HttpStatus.CONFLICT,
                    "template_not_runtime_usable",
                    "Template is not runtime-usable in its current lifecycle state."
            );
        }

        return templateDefinition;
    }

    private void validatePersistedTemplate(
            TemplateDefinitionEntity templateDefinition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        try {
            templateDefinitionValidationService.validate(templateDefinition, fields, statuses, fieldOptions);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new RuntimeApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "runtime_template_metadata_invalid",
                    "Persisted template metadata is invalid for runtime use."
            );
        }
    }

    private Map<String, String> validateAndNormalizeFieldValues(
            Map<String, Object> rawFieldValues,
            List<TemplateFieldEntity> templateFields,
            Map<String, List<TemplateFieldOptionEntity>> selectOptionsByFieldKey
    ) {
        Map<String, Object> fieldValues = rawFieldValues == null ? Map.of() : rawFieldValues;
        Map<String, TemplateFieldEntity> fieldsByKey = templateFields.stream()
                .collect(Collectors.toMap(TemplateFieldEntity::getFieldKey, Function.identity()));
        Map<String, String> normalizedValues = new LinkedHashMap<>();

        for (String suppliedField : fieldValues.keySet()) {
            if (!fieldsByKey.containsKey(suppliedField)) {
                throw badRequest(
                        "runtime_unsupported_field",
                        "Runtime record contains unsupported fields.",
                        suppliedField,
                        "Unsupported field for this template."
                );
            }
        }

        for (TemplateFieldEntity field : templateFields) {
            Object rawValue = fieldValues.get(field.getFieldKey());

            if (field.isRequired() && isBlankValue(rawValue)) {
                throw badRequest(
                        "runtime_required_field_missing",
                        "Runtime record is missing required fields.",
                        field.getFieldKey(),
                        field.getLabel() + " is required."
                );
            }

            if (isBlankValue(rawValue)) {
                continue;
            }

            normalizedValues.put(field.getFieldKey(), normalizeValue(
                    field,
                    rawValue,
                    selectOptionsByFieldKey.getOrDefault(field.getFieldKey(), List.of())
            ));
        }

        return normalizedValues;
    }

    private boolean isBlankValue(Object value) {
        return value == null || (value instanceof String text && text.trim().isEmpty());
    }

    private String normalizeValue(
            TemplateFieldEntity field,
            Object rawValue,
            List<TemplateFieldOptionEntity> selectOptions
    ) {
        return switch (field.getFieldType()) {
            case "text", "textarea" -> requireStringValue(field, rawValue);
            case "select" -> normalizeSelect(field, rawValue, selectOptions);
            case "url" -> normalizeUrl(field, rawValue);
            case "date" -> normalizeDate(field, rawValue);
            case "number" -> normalizeNumber(field, rawValue);
            default -> throw new RuntimeApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "runtime_template_metadata_invalid",
                    "Persisted template metadata is invalid for runtime use."
            );
        };
    }

    private String requireStringValue(TemplateFieldEntity field, Object rawValue) {
        if (!(rawValue instanceof String text)) {
            throw invalidType(field);
        }

        return text.trim();
    }

    private String normalizeSelect(
            TemplateFieldEntity field,
            Object rawValue,
            List<TemplateFieldOptionEntity> selectOptions
    ) {
        String text = requireStringValue(field, rawValue);
        if (selectOptions.isEmpty()) {
            throw new RuntimeApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "runtime_template_metadata_invalid",
                    "Persisted template metadata is invalid for runtime use."
            );
        }

        boolean allowedValue = selectOptions.stream()
                .map(TemplateFieldOptionEntity::getOptionValue)
                .anyMatch(optionValue -> optionValue.equals(text));

        if (!allowedValue) {
            throw badRequest(
                    "invalid_select_option",
                    "Runtime record validation failed.",
                    field.getFieldKey(),
                    "Selected value is not allowed."
            );
        }

        return text;
    }

    private String normalizeUrl(TemplateFieldEntity field, Object rawValue) {
        String text = requireStringValue(field, rawValue);

        try {
            URI uri = URI.create(text);
            if (uri.getScheme() == null || uri.getHost() == null) {
                throw invalidType(field);
            }
        } catch (IllegalArgumentException exception) {
            throw invalidType(field);
        }

        return text;
    }

    private String normalizeDate(TemplateFieldEntity field, Object rawValue) {
        String text = requireStringValue(field, rawValue);

        try {
            return LocalDate.parse(text).toString();
        } catch (DateTimeParseException exception) {
            throw invalidType(field);
        }
    }

    private String normalizeNumber(TemplateFieldEntity field, Object rawValue) {
        try {
            if (rawValue instanceof Number number) {
                return new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
            }

            if (rawValue instanceof String text) {
                return new BigDecimal(text.trim()).stripTrailingZeros().toPlainString();
            }
        } catch (NumberFormatException exception) {
            throw invalidType(field);
        }

        throw invalidType(field);
    }

    private RuntimeApiException invalidType(TemplateFieldEntity field) {
        return badRequest(
                "runtime_invalid_field_value",
                "Runtime record contains invalid field values.",
                field.getFieldKey(),
                "Invalid value for field type " + field.getFieldType() + "."
        );
    }

    private RuntimeApiException badRequest(String code, String message, String field, String fieldMessage) {
        return new RuntimeApiException(
                HttpStatus.BAD_REQUEST,
                code,
                message,
                List.of(new RuntimeFieldError(field, fieldMessage))
        );
    }

    private String buildTitle(TemplateDefinitionEntity templateDefinition, Map<String, String> fieldValues) {
        return fieldValues.values().stream()
                .filter(value -> !value.isBlank())
                .findFirst()
                .orElse(templateDefinition.getName() + " record");
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw badRequest("runtime_request_invalid", message, message.split(" ")[0], message);
        }

        return value.trim();
    }

    private List<TemplateFieldOptionEntity> loadFieldOptions(List<TemplateFieldEntity> templateFields) {
        if (templateFields.isEmpty()) {
            return List.of();
        }

        return templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(
                templateFields.stream().map(TemplateFieldEntity::getId).toList()
        );
    }

    private Map<String, List<TemplateFieldOptionEntity>> loadOptionsByFieldKey(List<TemplateFieldEntity> templateFields) {
        Map<String, List<TemplateFieldOptionEntity>> optionsByFieldKey = new LinkedHashMap<>();
        Map<String, String> fieldKeyById = templateFields.stream()
                .collect(Collectors.toMap(TemplateFieldEntity::getId, TemplateFieldEntity::getFieldKey));

        for (TemplateFieldOptionEntity option : loadFieldOptions(templateFields)) {
            String fieldKey = fieldKeyById.get(option.getTemplateFieldId());
            if (fieldKey == null) {
                continue;
            }

            optionsByFieldKey.computeIfAbsent(fieldKey, ignored -> new java.util.ArrayList<>()).add(option);
        }

        return optionsByFieldKey;
    }

    private List<TemplateFieldOptionEntity> flattenOptions(Map<String, List<TemplateFieldOptionEntity>> optionsByFieldKey) {
        return optionsByFieldKey.values().stream()
                .flatMap(List::stream)
                .toList();
    }
}
