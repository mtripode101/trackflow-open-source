package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.event.log.infrastructure.persistence.DomainEventEntity;
import com.trackflow.backend.event.log.infrastructure.persistence.DomainEventRepository;
import com.trackflow.backend.module.runtime.api.ChangeGenericRuntimeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeNoteRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordSummaryResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeTimelineItemResponse;
import com.trackflow.backend.module.runtime.api.UpdateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import com.trackflow.backend.module.runtime.application.RuntimeApiException;
import com.trackflow.backend.module.runtime.application.RuntimeFieldError;
import com.trackflow.backend.module.runtime.application.TemplateDefinitionValidationService;
import com.trackflow.backend.module.runtime.application.TemplateLifecycleStatus;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteRepository;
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
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class GenericRecordRuntimeServiceImpl implements GenericRecordRuntimeService {

    private static final String SOURCE_SERVICE = "trackflow-backend";
    private static final int NOTE_MAX_LENGTH = 2000;
    private static final Set<String> PROTECTED_FIELD_KEYS = Set.of(
            "publicId",
            "recordId",
            "templateId",
            "templateVersion",
            "recordType",
            "status",
            "createdAt",
            "workspaceId",
            "moduleInstanceId",
            "actorId"
    );

    private final TemplateDefinitionRepository templateDefinitionRepository;
    private final TemplateFieldRepository templateFieldRepository;
    private final TemplateFieldOptionRepository templateFieldOptionRepository;
    private final TemplateStatusRepository templateStatusRepository;
    private final TemplateDefinitionValidationService templateDefinitionValidationService;
    private final RecordRepository recordRepository;
    private final RecordFieldValueRepository recordFieldValueRepository;
    private final RecordStatusRepository recordStatusRepository;
    private final AuditLogRepository auditLogRepository;
    private final NoteRepository noteRepository;
    private final DomainEventRepository domainEventRepository;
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
            NoteRepository noteRepository,
            DomainEventRepository domainEventRepository,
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
        this.noteRepository = noteRepository;
        this.domainEventRepository = domainEventRepository;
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
                actorId,
                actorId,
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
                actorId,
                actorId,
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
                        record.getCreatedBy(),
                        record.getOwnedBy(),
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
                record.getCreatedBy(),
                record.getOwnedBy(),
                record.getCreatedAt(),
                fieldValues
        );
    }

    @Override
    @Transactional
    public GenericRuntimeRecordSummaryResponse changeStatus(
            String templateId,
            String publicId,
            ChangeGenericRuntimeRecordStatusRequest request
    ) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplateForStatusTransition(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        List<TemplateFieldOptionEntity> fieldOptions = loadFieldOptions(templateFields);
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses, fieldOptions);

        if (publicId == null || publicId.isBlank()) {
            throw badRequest("runtime_request_invalid", "publicId is required.", "publicId", "publicId is required.");
        }

        String targetStatus = normalizeStatus(request == null ? null : request.status());
        String workspaceId = requireNonBlank(request == null ? null : request.workspaceId(), "workspaceId is required.");
        String moduleInstanceId = requireNonBlank(
                request == null ? null : request.moduleInstanceId(),
                "moduleInstanceId is required."
        );
        String actorId = requireNonBlank(request == null ? null : request.actorId(), "actorId is required.");

        if (!supportsStatus(templateStatuses, targetStatus)) {
            throw badRequest(
                    "invalid_runtime_status",
                    "Runtime status is not defined by this template.",
                    "status",
                    "Status is not allowed for this template."
            );
        }

        RecordEntity record = recordRepository
                .findFirstByWorkspaceIdAndModuleInstanceIdAndPublicIdAndDeletedFalse(
                        workspaceId,
                        moduleInstanceId,
                        publicId.trim()
                )
                .orElseThrow(() -> new RuntimeApiException(
                        HttpStatus.NOT_FOUND,
                        "runtime_record_not_found",
                        "Runtime record not found."
                ));

        validateRecordBelongsToTemplate(record, templateDefinition);

        String previousStatus = recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc(record.getId())
                .map(RecordStatusEntity::getStatus)
                .orElse(templateDefinition.getInitialStatus());

        if (previousStatus.equals(targetStatus)) {
            throw badRequest(
                    "runtime_status_transition_invalid",
                    "Runtime status transition is invalid.",
                    "status",
                    "Record is already in the requested status."
            );
        }

        OffsetDateTime now = OffsetDateTime.now();
        String correlationId = "corr-" + UUID.randomUUID();

        record.touch(now);
        recordRepository.save(record);

        recordStatusRepository.save(new RecordStatusEntity(
                UUID.randomUUID().toString(),
                record.getId(),
                targetStatus,
                now,
                actorId
        ));

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                workspaceId,
                moduleInstanceId,
                record.getId(),
                "runtime.status_changed",
                actorId,
                correlationId,
                "Runtime record status changed from " + previousStatus + " to " + targetStatus + ".",
                now
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", record.getPublicId());
        payload.put("templateVersion", templateDefinition.getTemplateVersion());
        payload.put("previousStatus", previousStatus);
        payload.put("newStatus", targetStatus);

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "runtime.status_changed",
                1,
                now,
                SOURCE_SERVICE,
                workspaceId,
                moduleInstanceId,
                record.getId(),
                templateDefinition.getRecordType(),
                correlationId,
                "cmd-" + record.getId(),
                templateDefinition.getTemplateId(),
                actorId,
                payload
        ));

        Map<String, String> fieldValues = recordFieldValueRepository.findByRecordIdIn(List.of(record.getId()))
                .stream()
                .collect(Collectors.toMap(
                        RecordFieldValueEntity::getFieldName,
                        RecordFieldValueEntity::getFieldValue,
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        return new GenericRuntimeRecordSummaryResponse(
                record.getPublicId(),
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                templateDefinition.getRecordType(),
                targetStatus,
                record.getCreatedBy(),
                record.getOwnedBy(),
                record.getCreatedAt(),
                fieldValues
        );
    }

    @Override
    @Transactional
    public GenericRuntimeRecordSummaryResponse updateRecord(
            String templateId,
            String publicId,
            UpdateGenericRuntimeRecordRequest request
    ) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplateForStatusTransition(templateId);
        List<TemplateFieldEntity> templateFields = templateFieldRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());
        Map<String, List<TemplateFieldOptionEntity>> selectOptionsByFieldKey = loadOptionsByFieldKey(templateFields);
        List<TemplateStatusEntity> templateStatuses = templateStatusRepository
                .findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinition.getId());

        validatePersistedTemplate(templateDefinition, templateFields, templateStatuses, flattenOptions(selectOptionsByFieldKey));

        Map<String, String> normalizedFieldValues = validateAndNormalizeEditableFieldValues(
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
        RecordEntity record = loadRuntimeRecord(templateDefinition, publicId, workspaceId, moduleInstanceId);
        String currentStatus = recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc(record.getId())
                .map(RecordStatusEntity::getStatus)
                .orElse(templateDefinition.getInitialStatus());

        OffsetDateTime now = OffsetDateTime.now();
        String correlationId = "corr-" + UUID.randomUUID();

        recordFieldValueRepository.deleteByRecordId(record.getId());
        for (Map.Entry<String, String> fieldValue : normalizedFieldValues.entrySet()) {
            recordFieldValueRepository.save(new RecordFieldValueEntity(
                    UUID.randomUUID().toString(),
                    record.getId(),
                    fieldValue.getKey(),
                    fieldValue.getValue(),
                    now
            ));
        }

        record.touch(now);
        recordRepository.save(record);

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                workspaceId,
                moduleInstanceId,
                record.getId(),
                "runtime.record_updated",
                actorId,
                correlationId,
                "Updated runtime record fields.",
                now
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", record.getPublicId());
        payload.put("templateVersion", templateDefinition.getTemplateVersion());
        payload.put("changedFields", normalizedFieldValues.keySet().stream().toList());

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "runtime.record_updated",
                1,
                now,
                SOURCE_SERVICE,
                workspaceId,
                moduleInstanceId,
                record.getId(),
                templateDefinition.getRecordType(),
                correlationId,
                "cmd-update-" + record.getId(),
                templateDefinition.getTemplateId(),
                actorId,
                payload
        ));

        return new GenericRuntimeRecordSummaryResponse(
                record.getPublicId(),
                templateDefinition.getTemplateId(),
                templateDefinition.getTemplateVersion(),
                templateDefinition.getRecordType(),
                currentStatus,
                record.getCreatedBy(),
                record.getOwnedBy(),
                record.getCreatedAt(),
                normalizedFieldValues
        );
    }

    @Override
    public List<GenericRuntimeTimelineItemResponse> getTimeline(
            String templateId,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    ) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        String resolvedWorkspaceId = requireNonBlank(workspaceId, "workspaceId is required.");
        String resolvedModuleInstanceId = requireNonBlank(moduleInstanceId, "moduleInstanceId is required.");
        RecordEntity record = loadRuntimeRecord(templateDefinition, publicId, resolvedWorkspaceId, resolvedModuleInstanceId);

        List<GenericRuntimeTimelineItemResponse> items = new java.util.ArrayList<>();
        for (DomainEventEntity event : domainEventRepository.findByRecordIdOrderByOccurredAtDesc(record.getId())) {
            if ("runtime.record_created".equals(event.getEventType())
                    || "runtime.status_changed".equals(event.getEventType())
                    || "runtime.record_updated".equals(event.getEventType())) {
                items.add(toTimelineItem(event));
            }
        }
        for (NoteEntity note : noteRepository.findByRecordIdOrderByCreatedAtDesc(record.getId())) {
            items.add(toTimelineItem(note));
        }

        items.sort(java.util.Comparator.comparing(GenericRuntimeTimelineItemResponse::createdAt));
        return items;
    }

    @Override
    @Transactional
    public GenericRuntimeTimelineItemResponse addNote(
            String templateId,
            String publicId,
            CreateGenericRuntimeNoteRequest request
    ) {
        TemplateDefinitionEntity templateDefinition = loadActiveRuntimeTemplate(templateId);
        String workspaceId = requireNonBlank(request == null ? null : request.workspaceId(), "workspaceId is required.");
        String moduleInstanceId = requireNonBlank(
                request == null ? null : request.moduleInstanceId(),
                "moduleInstanceId is required."
        );
        String actorId = requireNonBlank(request == null ? null : request.actorId(), "actorId is required.");
        String noteText = normalizeNote(request == null ? null : request.note());
        RecordEntity record = loadRuntimeRecord(templateDefinition, publicId, workspaceId, moduleInstanceId);

        OffsetDateTime now = OffsetDateTime.now();
        String noteId = UUID.randomUUID().toString();
        String correlationId = "corr-" + noteId;
        NoteEntity note = new NoteEntity(noteId, workspaceId, moduleInstanceId, record.getId(), noteText, actorId, now);
        noteRepository.save(note);

        record.touch(now);
        recordRepository.save(record);

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                workspaceId,
                moduleInstanceId,
                record.getId(),
                "runtime.note_added",
                actorId,
                correlationId,
                "Runtime note added.",
                now
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", record.getPublicId());
        payload.put("templateVersion", templateDefinition.getTemplateVersion());
        payload.put("notePreview", buildPreview(noteText));

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "runtime.note_added",
                1,
                now,
                SOURCE_SERVICE,
                workspaceId,
                moduleInstanceId,
                record.getId(),
                templateDefinition.getRecordType(),
                correlationId,
                "cmd-note-" + noteId,
                templateDefinition.getTemplateId(),
                actorId,
                payload
        ));

        return toTimelineItem(note);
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

    private TemplateDefinitionEntity loadActiveRuntimeTemplateForStatusTransition(String templateId) {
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
                    "template_not_active",
                    "Only active templates can change runtime record status."
            );
        }

        return templateDefinition;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw badRequest(
                    "runtime_status_missing",
                    "Runtime status is required.",
                    "status",
                    "Status is required."
            );
        }

        return status.trim();
    }

    private boolean supportsStatus(List<TemplateStatusEntity> templateStatuses, String targetStatus) {
        return templateStatuses.stream()
                .map(TemplateStatusEntity::getStatusValue)
                .anyMatch(status -> status.equals(targetStatus));
    }

    private RecordEntity loadRuntimeRecord(
            TemplateDefinitionEntity templateDefinition,
            String publicId,
            String workspaceId,
            String moduleInstanceId
    ) {
        if (publicId == null || publicId.isBlank()) {
            throw badRequest("runtime_request_invalid", "publicId is required.", "publicId", "publicId is required.");
        }

        RecordEntity record = recordRepository
                .findFirstByWorkspaceIdAndModuleInstanceIdAndPublicIdAndDeletedFalse(
                        workspaceId,
                        moduleInstanceId,
                        publicId.trim()
                )
                .orElseThrow(() -> new RuntimeApiException(
                        HttpStatus.NOT_FOUND,
                        "runtime_record_not_found",
                        "Runtime record not found."
                ));

        validateRecordBelongsToTemplate(record, templateDefinition);
        return record;
    }

    private void validateRecordBelongsToTemplate(
            RecordEntity record,
            TemplateDefinitionEntity templateDefinition
    ) {
        boolean templateMatches = templateDefinition.getTemplateId().equals(record.getTemplateId());
        boolean recordTypeMatches = templateDefinition.getRecordType().equals(record.getRecordType());

        if (!templateMatches || !recordTypeMatches) {
            throw new RuntimeApiException(
                    HttpStatus.CONFLICT,
                    "runtime_template_mismatch",
                    "Runtime record does not belong to the requested template."
            );
        }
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

    private Map<String, String> validateAndNormalizeEditableFieldValues(
            Map<String, Object> rawFieldValues,
            List<TemplateFieldEntity> templateFields,
            Map<String, List<TemplateFieldOptionEntity>> selectOptionsByFieldKey
    ) {
        Map<String, Object> fieldValues = rawFieldValues == null ? Map.of() : rawFieldValues;
        for (String suppliedField : fieldValues.keySet()) {
            if (PROTECTED_FIELD_KEYS.contains(suppliedField)) {
                throw badRequest(
                        "runtime_field_not_editable",
                        "Runtime field is not editable.",
                        suppliedField,
                        "This field is managed by TrackFlow and cannot be edited here."
                );
            }
        }

        try {
            return validateAndNormalizeFieldValues(fieldValues, templateFields, selectOptionsByFieldKey);
        } catch (RuntimeApiException exception) {
            if ("runtime_unsupported_field".equals(exception.code())) {
                throw new RuntimeApiException(
                        exception.status(),
                        "unsupported_runtime_field",
                        exception.getMessage(),
                        exception.fieldErrors()
                );
            }
            if ("runtime_required_field_missing".equals(exception.code())) {
                throw new RuntimeApiException(
                        exception.status(),
                        "missing_required_field",
                        exception.getMessage(),
                        exception.fieldErrors()
                );
            }
            throw exception;
        }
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

    private String normalizeNote(String note) {
        if (note == null || note.isBlank()) {
            throw badRequest("runtime_note_required", "Runtime note is required.", "note", "Note is required.");
        }

        String normalized = note.trim();
        if (normalized.length() > NOTE_MAX_LENGTH) {
            throw badRequest(
                    "runtime_note_too_long",
                    "Runtime note is too long.",
                    "note",
                    "Note must be 2000 characters or fewer."
            );
        }

        return normalized;
    }

    private GenericRuntimeTimelineItemResponse toTimelineItem(DomainEventEntity event) {
        Map<String, Object> payload = event.getPayload() == null ? Map.of() : event.getPayload();
        String type = switch (event.getEventType()) {
            case "runtime.record_created" -> "runtime_record_created";
            case "runtime.status_changed" -> "runtime_status_changed";
            case "runtime.record_updated" -> "runtime_record_updated";
            default -> event.getEventType();
        };

        return new GenericRuntimeTimelineItemResponse(
                type,
                event.getOccurredAt(),
                event.getActorId(),
                buildTimelineMessage(type, payload),
                buildTimelineMetadata(type, payload)
        );
    }

    private GenericRuntimeTimelineItemResponse toTimelineItem(NoteEntity note) {
        return new GenericRuntimeTimelineItemResponse(
                "runtime_note_added",
                note.getCreatedAt(),
                note.getActorId(),
                "Added note: " + note.getText(),
                Map.of("note", note.getText())
        );
    }

    private String buildTimelineMessage(String type, Map<String, Object> payload) {
        return switch (type) {
            case "runtime_record_created" -> "Created runtime record";
            case "runtime_status_changed" -> "Changed status: "
                    + payload.getOrDefault("previousStatus", "unknown")
                    + " -> "
                    + payload.getOrDefault("newStatus", "unknown");
            case "runtime_record_updated" -> "Updated runtime record fields.";
            default -> "Runtime activity recorded";
        };
    }

    private Map<String, Object> buildTimelineMetadata(String type, Map<String, Object> payload) {
        if ("runtime_status_changed".equals(type)) {
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("previousStatus", payload.get("previousStatus"));
            metadata.put("newStatus", payload.get("newStatus"));
            return metadata;
        }
        if ("runtime_record_updated".equals(type)) {
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("changedFields", payload.get("changedFields"));
            return metadata;
        }

        return Map.of();
    }

    private String buildPreview(String text) {
        if (text.length() <= 80) {
            return text;
        }
        return text.substring(0, 77) + "...";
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
