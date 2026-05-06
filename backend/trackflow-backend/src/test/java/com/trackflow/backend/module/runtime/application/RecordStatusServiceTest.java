package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.application.impl.RecordStatusServiceImpl;
import com.trackflow.backend.module.runtime.api.ChangeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.RecordStatusResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecordStatusServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private RecordStatusRepository recordStatusRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private TemplateContextResolver templateContextResolver;

    @Mock
    private TemplateMetadataService templateMetadataService;

    @Captor
    private ArgumentCaptor<RecordStatusEntity> statusCaptor;

    @Captor
    private ArgumentCaptor<AuditLogEntity> auditCaptor;

    @Captor
    private ArgumentCaptor<DomainEventPayload> eventCaptor;

    private RecordStatusService recordStatusService;

    @BeforeEach
    void setUp() {
        recordStatusService = new RecordStatusServiceImpl(
                recordRepository,
                recordStatusRepository,
                auditLogRepository,
                eventPublisher,
                templateContextResolver,
                templateMetadataService
        );
    }

    @Test
    void changeStatusStoresNewStatusAuditAndEvent() {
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
        when(recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc("app-001"))
                .thenReturn(Optional.of(new RecordStatusEntity(
                        "status-001",
                        "app-001",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                        "user-001"
                )));
        when(templateContextResolver.resolveRuntimeContext("ws-001", "mod-001", "application"))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "application", "saved"));
        when(templateMetadataService.getTemplate("job-search"))
                .thenReturn(jobSearchTemplate());

        RecordStatusResponse response = recordStatusService.changeStatus(
                "app-001",
                new ChangeRecordStatusRequest("ws-001", "mod-001", "applied", "user-001", "corr-001")
        );

        verify(recordStatusRepository).save(statusCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());

        assertThat(statusCaptor.getValue().getStatus()).isEqualTo("applied");
        assertThat(auditCaptor.getValue().getAction()).isEqualTo("application.status_changed");
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("application.status_changed");
        assertThat(eventCaptor.getValue().templateId()).isEqualTo("job-search");
        assertThat(eventCaptor.getValue().payload())
                .containsEntry("previousStatus", "saved")
                .containsEntry("newStatus", "applied");
        assertThat(response.previousStatus()).isEqualTo("saved");
        assertThat(response.currentStatus()).isEqualTo("applied");
    }

    @Test
    void changeStatusRejectsUnsupportedStatusBeforePersistingChanges() {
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
        when(templateMetadataService.getTemplate("job-search"))
                .thenReturn(jobSearchTemplate());

        assertThatThrownBy(() -> recordStatusService.changeStatus(
                "app-001",
                new ChangeRecordStatusRequest("ws-001", "mod-001", "unsupported", "user-001", "corr-001")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported status for template job-search. Allowed values: saved, applied, interview, offer, rejected.");

        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
        verify(auditLogRepository, never()).save(any(AuditLogEntity.class));
        verify(eventPublisher, never()).publish(any(DomainEventPayload.class));
    }

    @Test
    void changeStatusRejectsRecordTypeMismatchBeforePersistingChanges() {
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
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "task", "saved"));

        assertThatThrownBy(() -> recordStatusService.changeStatus(
                "app-001",
                new ChangeRecordStatusRequest("ws-001", "mod-001", "applied", "user-001", "corr-001")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Record type does not match resolved template context.");

        verify(templateMetadataService, never()).getTemplate(any());
        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
        verify(auditLogRepository, never()).save(any(AuditLogEntity.class));
        verify(eventPublisher, never()).publish(any(DomainEventPayload.class));
    }

    private TemplateMetadata jobSearchTemplate() {
        return new TemplateMetadata(
                "job-search",
                1,
                "Job Search",
                "Track job applications through statuses, notes, and timeline events.",
                List.of(),
                List.of(
                        new TemplateStatusMetadata("saved", "Saved"),
                        new TemplateStatusMetadata("applied", "Applied"),
                        new TemplateStatusMetadata("interview", "Interview"),
                        new TemplateStatusMetadata("offer", "Offer"),
                        new TemplateStatusMetadata("rejected", "Rejected")
                )
        );
    }
}
