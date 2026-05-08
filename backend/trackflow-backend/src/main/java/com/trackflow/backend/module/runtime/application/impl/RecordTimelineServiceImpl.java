package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.event.log.infrastructure.persistence.DomainEventEntity;
import com.trackflow.backend.event.log.infrastructure.persistence.DomainEventRepository;
import com.trackflow.backend.module.runtime.application.RecordNotFoundException;
import com.trackflow.backend.module.runtime.application.RecordTimelineService;
import com.trackflow.backend.module.runtime.api.TimelineEntryResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Default timeline service implementation for generic runtime records.
 */
@Service
public class RecordTimelineServiceImpl implements RecordTimelineService {

    private final RecordRepository recordRepository;
    private final DomainEventRepository domainEventRepository;
    private final AuditLogRepository auditLogRepository;
    private final NoteRepository noteRepository;

    public RecordTimelineServiceImpl(
            RecordRepository recordRepository,
            DomainEventRepository domainEventRepository,
            AuditLogRepository auditLogRepository,
            NoteRepository noteRepository
    ) {
        this.recordRepository = recordRepository;
        this.domainEventRepository = domainEventRepository;
        this.auditLogRepository = auditLogRepository;
        this.noteRepository = noteRepository;
    }

    @Override
    public List<TimelineEntryResponse> getTimeline(String recordId, String workspaceId, String moduleInstanceId) {
        recordRepository.findByIdAndWorkspaceIdAndModuleInstanceIdAndDeletedFalse(recordId, workspaceId, moduleInstanceId)
                .orElseThrow(() -> new RecordNotFoundException());

        List<TimelineEntryResponse> entries = new ArrayList<>();

        for (DomainEventEntity event : domainEventRepository.findByRecordIdOrderByOccurredAtDesc(recordId)) {
            if ("note.created".equals(event.getEventType())) {
                continue;
            }
            entries.add(new TimelineEntryResponse(
                    event.getEventId(),
                    event.getEventType(),
                    "event",
                    event.getOccurredAt(),
                    buildEventTitle(event.getEventType()),
                    buildEventDescription(event)
            ));
        }

        for (AuditLogEntity auditLog : auditLogRepository.findByRecordIdOrderByCreatedAtDesc(recordId)) {
            if (isRepresentedByOtherSources(auditLog.getAction())) {
                continue;
            }
            entries.add(new TimelineEntryResponse(
                    auditLog.getId(),
                    auditLog.getAction(),
                    "audit",
                    auditLog.getCreatedAt(),
                    "Audit entry",
                    auditLog.getMessage()
            ));
        }

        for (NoteEntity note : noteRepository.findByRecordIdOrderByCreatedAtDesc(recordId)) {
            entries.add(new TimelineEntryResponse(
                    note.getId(),
                    "note.created",
                    "note",
                    note.getCreatedAt(),
                    "Note added",
                    note.getText()
            ));
        }

        entries.sort(Comparator.comparing(TimelineEntryResponse::occurredAt).reversed());
        return entries;
    }

    private boolean isRepresentedByOtherSources(String action) {
        return "application.created".equals(action)
                || action.endsWith(".status_changed")
                || "note.created".equals(action);
    }

    private String buildEventTitle(String eventType) {
        return switch (eventType) {
            case "application.created" -> "Application created";
            case "application.status_changed" -> "Status changed";
            default -> eventType;
        };
    }

    private String buildEventDescription(DomainEventEntity event) {
        Map<String, Object> payload = event.getPayload();
        return switch (event.getEventType()) {
            case "application.created" -> "Created " + payload.getOrDefault("title", "application") + ".";
            case "application.status_changed" -> "Status changed from "
                    + payload.getOrDefault("previousStatus", "unknown")
                    + " to "
                    + payload.getOrDefault("newStatus", "unknown")
                    + ".";
            default -> "Runtime event recorded.";
        };
    }
}
