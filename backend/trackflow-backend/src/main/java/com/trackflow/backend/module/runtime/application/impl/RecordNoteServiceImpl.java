package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.application.RecordNotFoundException;
import com.trackflow.backend.module.runtime.application.RecordNoteService;
import com.trackflow.backend.module.runtime.application.TemplateContextResolver;
import com.trackflow.backend.module.runtime.application.TemplateRuntimeContext;
import com.trackflow.backend.module.runtime.api.CreateNoteRequest;
import com.trackflow.backend.module.runtime.api.NoteResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Default note service implementation for generic runtime records.
 */
@Service
public class RecordNoteServiceImpl implements RecordNoteService {

    private static final String SOURCE_SERVICE = "trackflow-backend";

    private final RecordRepository recordRepository;
    private final NoteRepository noteRepository;
    private final AuditLogRepository auditLogRepository;
    private final EventPublisher eventPublisher;
    private final TemplateContextResolver templateContextResolver;

    public RecordNoteServiceImpl(
            RecordRepository recordRepository,
            NoteRepository noteRepository,
            AuditLogRepository auditLogRepository,
            EventPublisher eventPublisher,
            TemplateContextResolver templateContextResolver
    ) {
        this.recordRepository = recordRepository;
        this.noteRepository = noteRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
        this.templateContextResolver = templateContextResolver;
    }

    @Override
    @Transactional
    public NoteResponse addNote(String recordId, CreateNoteRequest request) {
        RecordEntity record = recordRepository.findByIdAndWorkspaceIdAndModuleInstanceIdAndDeletedFalse(
                        recordId,
                        request.workspaceId(),
                        request.moduleInstanceId()
                )
                .orElseThrow(() -> new RecordNotFoundException());

        OffsetDateTime now = OffsetDateTime.now();
        String noteId = UUID.randomUUID().toString();
        NoteEntity note = new NoteEntity(
                noteId,
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                request.text(),
                request.actorId(),
                now
        );
        noteRepository.save(note);

        record.touch(now);
        recordRepository.save(record);

        auditLogRepository.save(new AuditLogEntity(
                UUID.randomUUID().toString(),
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                "note.created",
                request.actorId(),
                request.correlationId(),
                "Note added to record.",
                now
        ));

        TemplateRuntimeContext runtimeContext = templateContextResolver.resolveRuntimeContext(
                request.workspaceId(),
                request.moduleInstanceId(),
                record.getRecordType()
        );

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("publicId", record.getPublicId());
        payload.put("recordTitle", record.getTitle());
        payload.put("notePreview", buildPreview(request.text()));

        eventPublisher.publish(new DomainEventPayload(
                UUID.randomUUID().toString(),
                "note.created",
                1,
                now,
                SOURCE_SERVICE,
                request.workspaceId(),
                request.moduleInstanceId(),
                recordId,
                record.getRecordType(),
                request.correlationId(),
                "cmd-note-" + noteId,
                runtimeContext.templateId(),
                request.actorId(),
                payload
        ));

        return new NoteResponse(noteId, recordId, record.getRecordType(), request.text(), now);
    }

    private String buildPreview(String text) {
        String normalized = text.strip();
        if (normalized.length() <= 80) {
            return normalized;
        }
        return normalized.substring(0, 77) + "...";
    }
}
