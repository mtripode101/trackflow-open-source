package com.trackflow.backend.module.runtime.application.impl;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.application.ApplicationService;
import com.trackflow.backend.module.runtime.application.RecordQueryService;
import com.trackflow.backend.module.runtime.application.TemplateContextResolver;
import com.trackflow.backend.module.runtime.application.TemplateRuntimeContext;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;

import jakarta.transaction.Transactional;

/**
 * Default application service implementation for the seeded Job Search template.
 */
@Service
public class ApplicationServiceImpl implements ApplicationService {

    private static final String SOURCE_SERVICE = "trackflow-backend";

    private final RecordRepository recordRepository;
    private final RecordFieldValueRepository recordFieldValueRepository;
    private final RecordStatusRepository recordStatusRepository;
    private final AuditLogRepository auditLogRepository;
    private final EventPublisher eventPublisher;
    private final TemplateContextResolver templateContextResolver;
    private final RecordQueryService recordQueryService;

    public ApplicationServiceImpl(
            RecordRepository recordRepository,
            RecordFieldValueRepository recordFieldValueRepository,
            RecordStatusRepository recordStatusRepository,
            AuditLogRepository auditLogRepository,
            EventPublisher eventPublisher,
            TemplateContextResolver templateContextResolver,
            RecordQueryService recordQueryService
    ) {
        this.recordRepository = recordRepository;
        this.recordFieldValueRepository = recordFieldValueRepository;
        this.recordStatusRepository = recordStatusRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
        this.templateContextResolver = templateContextResolver;                 
        this.recordQueryService = recordQueryService;
    }

    @Override
    @Transactional
    public ApplicationResponse createApplication(CreateApplicationRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        TemplateRuntimeContext runtimeContext = templateContextResolver.resolveRuntimeContext(
                request.workspaceId(),
                request.moduleInstanceId(),
                "application"
        );
        String recordId = UUID.randomUUID().toString();
        String publicId = "APP-" + Math.abs(UUID.randomUUID().hashCode());
        String title = request.role() + " @ " + request.company();

        RecordEntity record = new RecordEntity(
                recordId,
                request.workspaceId(),
                request.moduleInstanceId(),
                runtimeContext.recordType(),
                runtimeContext.templateId(),
                runtimeContext.templateVersion(),
                publicId,
                title,
                request.actorId(),
                request.actorId(),
                false,
                now,
                now,
                null
        );
        recordRepository.save(record);

        saveField(recordId, "company", request.company(), now);
        saveField(recordId, "role", request.role(), now);
        saveField(recordId, "jobLink", request.jobLink(), now);
        if (request.notes() != null && !request.notes().isBlank()) {
            saveField(recordId, "notes", request.notes(), now);
        }

        recordStatusRepository.save(new RecordStatusEntity(
                UUID.randomUUID().toString(),
                recordId,
                runtimeContext.initialStatus(),
                now,
                request.actorId()
        ));

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                "application.created",
                request.actorId(),
                request.correlationId(),
                "Application created with initial saved status.",
                now
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", publicId);
        payload.put("title", title);
        payload.put("company", request.company());
        payload.put("role", request.role());
        payload.put("initialStatus", runtimeContext.initialStatus());

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "application.created",
                1,
                now,
                SOURCE_SERVICE,
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                runtimeContext.recordType(),
                request.correlationId(),
                "cmd-" + recordId,
                runtimeContext.templateId(),
                request.actorId(),
                payload
        ));

        return new ApplicationResponse(
                recordId,
                publicId,
                title,
                request.company(),
                request.role(),
                runtimeContext.initialStatus(),
                now
        );
    }

    @Override
    public List<RecordListItemResponse> listApplications(String workspaceId, String moduleInstanceId) {
        return recordQueryService.listRecords(workspaceId, moduleInstanceId, "application");
    }

    private void saveField(String recordId, String fieldName, String fieldValue, OffsetDateTime now) {
        if (fieldValue == null || fieldValue.isBlank()) {
            return;
        }
        recordFieldValueRepository.save(new RecordFieldValueEntity(
                UUID.randomUUID().toString(),
                recordId,
                fieldName,
                fieldValue,
                now
        ));
    }
}
