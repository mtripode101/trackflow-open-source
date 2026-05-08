package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.application.RecordNotFoundException;
import com.trackflow.backend.module.runtime.application.RecordStatusService;
import com.trackflow.backend.module.runtime.application.TemplateContextResolver;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateRuntimeContext;
import com.trackflow.backend.module.runtime.application.TemplateStatusMetadata;
import com.trackflow.backend.module.runtime.api.ChangeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.RecordStatusResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Default status service implementation for generic runtime records.
 */
@Service
public class RecordStatusServiceImpl implements RecordStatusService {

    private static final String SOURCE_SERVICE = "trackflow-backend";

    private final RecordRepository recordRepository;
    private final RecordStatusRepository recordStatusRepository;
    private final AuditLogRepository auditLogRepository;
    private final EventPublisher eventPublisher;
    private final TemplateContextResolver templateContextResolver;
    private final TemplateMetadataService templateMetadataService;

    public RecordStatusServiceImpl(
            RecordRepository recordRepository,
            RecordStatusRepository recordStatusRepository,
            AuditLogRepository auditLogRepository,
            EventPublisher eventPublisher,
            TemplateContextResolver templateContextResolver,
            TemplateMetadataService templateMetadataService
    ) {
        this.recordRepository = recordRepository;
        this.recordStatusRepository = recordStatusRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
        this.templateContextResolver = templateContextResolver;
        this.templateMetadataService = templateMetadataService;
    }

    @Override
    @Transactional
    public RecordStatusResponse changeStatus(String recordId, ChangeRecordStatusRequest request) {
        RecordEntity record = recordRepository.findByIdAndWorkspaceIdAndModuleInstanceIdAndDeletedFalse(
                        recordId,
                        request.workspaceId(),
                        request.moduleInstanceId()
                )
                .orElseThrow(() -> new RecordNotFoundException());

        TemplateRuntimeContext runtimeContext = templateContextResolver.resolveRuntimeContext(
                request.workspaceId(),
                request.moduleInstanceId(),
                record.getRecordType()
        );
        validateRecordType(record, runtimeContext);
        validateTargetStatus(request.targetStatus(), runtimeContext);

        OffsetDateTime now = OffsetDateTime.now();
        String previousStatus = recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc(recordId)
                .map(RecordStatusEntity::getStatus)
                .orElse(null);

        if (request.targetStatus().equals(previousStatus)) {
            return new RecordStatusResponse(recordId, record.getRecordType(), previousStatus, previousStatus, now);
        }

        recordStatusRepository.save(new RecordStatusEntity(
                UUID.randomUUID().toString(),
                recordId,
                request.targetStatus(),
                now,
                request.actorId()
        ));

        record.touch(now);
        recordRepository.save(record);

        String action = record.getRecordType() + ".status_changed";
        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                action,
                request.actorId(),
                request.correlationId(),
                "Status changed from " + previousStatus + " to " + request.targetStatus() + ".",
                now
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", record.getPublicId());
        payload.put("title", record.getTitle());
        payload.put("previousStatus", previousStatus);
        payload.put("newStatus", request.targetStatus());

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                action,
                1,
                now,
                SOURCE_SERVICE,
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                record.getRecordType(),
                request.correlationId(),
                "cmd-status-" + recordId,
                runtimeContext.templateId(),
                request.actorId(),
                payload
        ));

        return new RecordStatusResponse(
                recordId,
                record.getRecordType(),
                previousStatus,
                request.targetStatus(),
                now
        );
    }

    private void validateRecordType(RecordEntity record, TemplateRuntimeContext runtimeContext) {
        if (!runtimeContext.recordType().equals(record.getRecordType())) {
            throw new IllegalArgumentException(
                    "Record type does not match resolved template context."
            );
        }
    }

    private void validateTargetStatus(String targetStatus, TemplateRuntimeContext runtimeContext) {
        List<TemplateStatusMetadata> allowedStatuses = templateMetadataService
                .getTemplate(runtimeContext.templateId())
                .statuses();

        boolean supportedStatus = allowedStatuses.stream()
                .anyMatch(status -> status.value().equals(targetStatus));

        if (!supportedStatus) {
            throw new IllegalArgumentException(
                    "Unsupported status for template " + runtimeContext.templateId()
                            + ". Allowed values: " + allowedStatusValues(allowedStatuses) + "."
            );
        }
    }

    private String allowedStatusValues(List<TemplateStatusMetadata> allowedStatuses) {
        return String.join(", ", allowedStatuses.stream().map(TemplateStatusMetadata::value).toList());
    }
}
