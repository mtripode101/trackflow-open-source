package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordSummaryResponse;
import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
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
import org.springframework.web.server.ResponseStatusException;

@Service
public class GenericRecordRuntimeServiceImpl implements GenericRecordRuntimeService {

    private static final String SOURCE_SERVICE = "trackflow-backend";
    private static final String DEFAULT_WORKSPACE_ID = "workspace-default";
    private static final String DEFAULT_ACTOR_ID = "system";

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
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
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses);

        Map<String, String> normalizedFieldValues = validateAndNormalizeFieldValues(
                request == null ? Map.of() : request.fieldValues(),
                templateFields
        );

        OffsetDateTime now = OffsetDateTime.now();
        String recordId = UUID.randomUUID().toString();
        String publicId = "REC-" + Math.abs(UUID.randomUUID().hashCode());
        String moduleInstanceId = runtimeModuleInstanceId(templateDefinition.getTemplateId());
        String correlationId = "corr-" + recordId;
        String title = buildTitle(templateDefinition, normalizedFieldValues);

        RecordEntity record = new RecordEntity(
                recordId,
                DEFAULT_WORKSPACE_ID,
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
                DEFAULT_ACTOR_ID
        ));

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                DEFAULT_WORKSPACE_ID,
                moduleInstanceId,
                recordId,
                "runtime.record_created",
                DEFAULT_ACTOR_ID,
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
                DEFAULT_WORKSPACE_ID,
                moduleInstanceId,
                recordId,
                templateDefinition.getRecordType(),
                correlationId,
                "cmd-" + recordId,
                templateDefinition.getTemplateId(),
                DEFAULT_ACTOR_ID,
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
    public List<GenericRuntimeRecordSummaryResponse> listRecords(String templateId) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses);

        List<RecordEntity> records = recordRepository
                .findByWorkspaceIdAndModuleInstanceIdAndRecordTypeAndDeletedFalseOrderByCreatedAtDesc(
                        DEFAULT_WORKSPACE_ID,
                        runtimeModuleInstanceId(templateDefinition.getTemplateId()),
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
    public GenericRuntimeRecordSummaryResponse getRecord(String templateId, String publicId) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses);

        if (publicId == null || publicId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "publicId is required.");
        }

        RecordEntity record = recordRepository
                .findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                        DEFAULT_WORKSPACE_ID,
                        runtimeModuleInstanceId(templateDefinition.getTemplateId()),
                        templateDefinition.getTemplateId(),
                        publicId.trim()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Runtime record not found: " + publicId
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "templateId is required.");
        }

        TemplateDefinitionEntity templateDefinition = templateDefinitionRepository
                .findFirstByTemplateIdOrderByTemplateVersionDesc(templateId.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId));

        TemplateLifecycleStatus lifecycleStatus =
                TemplateLifecycleStatus.fromPersistenceValue(templateDefinition.getLifecycleStatus());

        if (lifecycleStatus != TemplateLifecycleStatus.ACTIVE || !templateDefinition.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active templates can be used to create runtime records."
            );
        }

        return templateDefinition;
    }

    private void validatePersistedTemplate(
            TemplateDefinitionEntity templateDefinition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        try {
            templateDefinitionValidationService.validate(templateDefinition, fields, statuses);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Persisted template metadata is invalid for template: " + templateDefinition.getTemplateId(),
                    exception
            );
        }
    }

    private Map<String, String> validateAndNormalizeFieldValues(
            Map<String, Object> rawFieldValues,
            List<TemplateFieldEntity> templateFields
    ) {
        Map<String, Object> fieldValues = rawFieldValues == null ? Map.of() : rawFieldValues;
        Map<String, TemplateFieldEntity> fieldsByKey = templateFields.stream()
                .collect(Collectors.toMap(TemplateFieldEntity::getFieldKey, Function.identity()));
        Map<String, String> normalizedValues = new LinkedHashMap<>();

        for (String suppliedField : fieldValues.keySet()) {
            if (!fieldsByKey.containsKey(suppliedField)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported field for template: " + suppliedField);
            }
        }

        for (TemplateFieldEntity field : templateFields) {
            Object rawValue = fieldValues.get(field.getFieldKey());

            if (field.isRequired() && isBlankValue(rawValue)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Required field is missing: " + field.getFieldKey());
            }

            if (isBlankValue(rawValue)) {
                continue;
            }

            normalizedValues.put(field.getFieldKey(), normalizeValue(field, rawValue));
        }

        return normalizedValues;
    }

    private boolean isBlankValue(Object value) {
        return value == null || (value instanceof String text && text.trim().isEmpty());
    }

    private String normalizeValue(TemplateFieldEntity field, Object rawValue) {
        return switch (field.getFieldType()) {
            case "text", "textarea", "select" -> requireStringValue(field, rawValue);
            case "url" -> normalizeUrl(field, rawValue);
            case "date" -> normalizeDate(field, rawValue);
            case "number" -> normalizeNumber(field, rawValue);
            default -> throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Persisted template field type is unsupported: " + field.getFieldType()
            );
        };
    }

    private String requireStringValue(TemplateFieldEntity field, Object rawValue) {
        if (!(rawValue instanceof String text)) {
            throw invalidType(field);
        }

        return text.trim();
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

    private ResponseStatusException invalidType(TemplateFieldEntity field) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid value for field " + field.getFieldKey() + " of type " + field.getFieldType() + "."
        );
    }

    private String buildTitle(TemplateDefinitionEntity templateDefinition, Map<String, String> fieldValues) {
        return fieldValues.values().stream()
                .filter(value -> !value.isBlank())
                .findFirst()
                .orElse(templateDefinition.getName() + " record");
    }

    private String runtimeModuleInstanceId(String templateId) {
        return "template-" + templateId;
    }
}
