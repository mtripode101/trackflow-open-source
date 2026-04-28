package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.trackflow.backend.event.log.infrastructure.persistence.DomainEventEntity;
import com.trackflow.backend.event.log.infrastructure.persistence.DomainEventRepository;
import com.trackflow.backend.module.runtime.application.impl.RecordTimelineServiceImpl;
import com.trackflow.backend.module.runtime.api.TimelineEntryResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecordTimelineServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private DomainEventRepository domainEventRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private NoteRepository noteRepository;

    private RecordTimelineService recordTimelineService;

    @BeforeEach
    void setUp() {
        recordTimelineService = new RecordTimelineServiceImpl(
                recordRepository,
                domainEventRepository,
                auditLogRepository,
                noteRepository
        );
    }

    @Test
    void getTimelineMergesEventsAndNotesWithoutDuplicateNoteEvent() {
        RecordEntity record = new RecordEntity(
                "app-001",
                "ws-001",
                "mod-001",
                "application",
                "APP-001",
                "Backend Engineer @ Acme",
                false,
                OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                null
        );

        when(recordRepository.findByIdAndWorkspaceIdAndModuleInstanceIdAndDeletedFalse("app-001", "ws-001", "mod-001"))
                .thenReturn(Optional.of(record));
        when(domainEventRepository.findByRecordIdOrderByOccurredAtDesc("app-001"))
                .thenReturn(List.of(
                        new DomainEventEntity(
                                "evt-002",
                                "application.status_changed",
                                1,
                                OffsetDateTime.parse("2026-04-27T14:00:00Z"),
                                "trackflow-backend",
                                "ws-001",
                                "mod-001",
                                "app-001",
                                "application",
                                "corr-002",
                                "cmd-002",
                                "tpl-job-search-v1",
                                "user-001",
                                Map.of("previousStatus", "saved", "newStatus", "applied")
                        ),
                        new DomainEventEntity(
                                "evt-001",
                                "application.created",
                                1,
                                OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                                "trackflow-backend",
                                "ws-001",
                                "mod-001",
                                "app-001",
                                "application",
                                "corr-001",
                                "cmd-001",
                                "tpl-job-search-v1",
                                "user-001",
                                Map.of("title", "Backend Engineer @ Acme")
                        ),
                        new DomainEventEntity(
                                "evt-note",
                                "note.created",
                                1,
                                OffsetDateTime.parse("2026-04-27T15:00:00Z"),
                                "trackflow-backend",
                                "ws-001",
                                "mod-001",
                                "app-001",
                                "application",
                                "corr-003",
                                "cmd-003",
                                "tpl-job-search-v1",
                                "user-001",
                                Map.of("notePreview", "Follow up tomorrow.")
                        )
                ));
        when(auditLogRepository.findByRecordIdOrderByCreatedAtDesc("app-001"))
                .thenReturn(List.of(
                        new AuditLogEntity(
                                "audit-001",
                                "ws-001",
                                "mod-001",
                                "app-001",
                                "application.created",
                                "user-001",
                                "corr-001",
                                "Application created.",
                                OffsetDateTime.parse("2026-04-27T13:00:19Z")
                        )
                ));
        when(noteRepository.findByRecordIdOrderByCreatedAtDesc("app-001"))
                .thenReturn(List.of(
                        new NoteEntity(
                                "note-001",
                                "ws-001",
                                "mod-001",
                                "app-001",
                                "Follow up tomorrow.",
                                "user-001",
                                OffsetDateTime.parse("2026-04-27T15:00:00Z")
                        )
                ));

        List<TimelineEntryResponse> timeline = recordTimelineService.getTimeline("app-001", "ws-001", "mod-001");

        assertThat(timeline).hasSize(3);
        assertThat(timeline)
                .extracting(TimelineEntryResponse::entryType)
                .containsExactly("note.created", "application.status_changed", "application.created");
    }
}
