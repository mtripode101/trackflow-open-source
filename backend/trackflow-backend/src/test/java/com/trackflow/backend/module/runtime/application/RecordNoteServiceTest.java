package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.application.impl.RecordNoteServiceImpl;
import com.trackflow.backend.module.runtime.api.CreateNoteRequest;
import com.trackflow.backend.module.runtime.api.NoteResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.NoteRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecordNoteServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private TemplateContextResolver templateContextResolver;

    @Captor
    private ArgumentCaptor<NoteEntity> noteCaptor;

    @Captor
    private ArgumentCaptor<AuditLogEntity> auditCaptor;

    @Captor
    private ArgumentCaptor<DomainEventPayload> eventCaptor;

    private RecordNoteService recordNoteService;

    @BeforeEach
    void setUp() {
        recordNoteService = new RecordNoteServiceImpl(
                recordRepository,
                noteRepository,
                auditLogRepository,
                eventPublisher,
                templateContextResolver
        );
    }

    @Test
    void addNoteStoresFirstClassNoteAuditAndEvent() {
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
        when(templateContextResolver.resolveRuntimeContext("ws-001", "mod-001", "application"))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "application", "saved"));

        NoteResponse response = recordNoteService.addNote(
                "app-001",
                new CreateNoteRequest("ws-001", "mod-001", "Follow up tomorrow.", "user-001", "corr-001")
        );

        verify(noteRepository).save(noteCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());

        assertThat(noteCaptor.getValue().getRecordId()).isEqualTo("app-001");
        assertThat(noteCaptor.getValue().getText()).isEqualTo("Follow up tomorrow.");
        assertThat(auditCaptor.getValue().getAction()).isEqualTo("note.created");
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("note.created");
        assertThat(eventCaptor.getValue().templateId()).isEqualTo("job-search");
        assertThat(response.recordId()).isEqualTo("app-001");
        assertThat(response.text()).isEqualTo("Follow up tomorrow.");
    }
}
