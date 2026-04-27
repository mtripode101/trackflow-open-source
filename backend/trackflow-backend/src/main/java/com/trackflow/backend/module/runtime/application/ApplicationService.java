package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Handles the first Job Search application creation flow.
 */
@Service
public class ApplicationService {

    private static final String RECORD_TYPE = "application";
    private static final String SOURCE_SERVICE = "trackflow-backend";

    private final RecordRepository recordRepository;
    private final RecordFieldValueRepository recordFieldValueRepository;
    private final RecordStatusRepository recordStatusRepository;
    private final AuditLogRepository auditLogRepository;
    private final EventPublisher eventPublisher;
    private final TemplateContextResolver templateContextResolver;

    public ApplicationService(
            RecordRepository recordRepository,
            RecordFieldValueRepository recordFieldValueRepository,
            RecordStatusRepository recordStatusRepository,
            AuditLogRepository auditLogRepository,
            EventPublisher eventPublisher,
            TemplateContextResolver templateContextResolver
    ) {
        this.recordRepository = recordRepository;
        this.recordFieldValueRepository = recordFieldValueRepository;
        this.recordStatusRepository = recordStatusRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
        this.templateContextResolver = templateContextResolver;
    }

    /**
     * Creates an application record, stores the first status, writes audit, and persists the domain event.
     *
     * @param request the incoming request
     * @return the created application response
     */
    @Transactional
    public ApplicationResponse createApplication(CreateApplicationRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        String recordId = UUID.randomUUID().toString();
        String publicId = "APP-" + Math.abs(UUID.randomUUID().hashCode());
        String title = request.role() + " @ " + request.company();
        String templateId = templateContextResolver.resolveTemplateId(
                request.workspaceId(),
                request.moduleInstanceId(),
                RECORD_TYPE
        );

        RecordEntity record = new RecordEntity(
                recordId,
                request.workspaceId(),
                request.moduleInstanceId(),
                RECORD_TYPE,
                publicId,
                title,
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
                "saved",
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
        payload.put("initialStatus", "saved");

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "application.created",
                1,
                now,
                SOURCE_SERVICE,
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                RECORD_TYPE,
                request.correlationId(),
                "cmd-" + recordId,
                templateId,
                request.actorId(),
                payload
        ));

        // TODO: Add status change flow after the first create-application slice is stable.
        // TODO: Add note creation as a dedicated runtime operation instead of a simple field value.
        // TODO: Build timeline reads from event_log.domain_events and audit entries.
        // TODO: Add pipeline grouping endpoint for the Job Search board view.

        return new ApplicationResponse(recordId, publicId, title, request.company(), request.role(), "saved", now);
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
