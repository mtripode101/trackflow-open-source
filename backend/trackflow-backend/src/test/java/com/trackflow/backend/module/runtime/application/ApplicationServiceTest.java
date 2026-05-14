package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import com.trackflow.backend.module.runtime.application.impl.ApplicationServiceImpl;
import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.AuditLogRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private RecordFieldValueRepository recordFieldValueRepository;

    @Mock
    private RecordStatusRepository recordStatusRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private TemplateContextResolver templateContextResolver;

    @Mock
    private RecordQueryService recordQueryService;

    @Captor
    private ArgumentCaptor<RecordEntity> recordCaptor;

    @Captor
    private ArgumentCaptor<RecordFieldValueEntity> fieldCaptor;

    @Captor
    private ArgumentCaptor<RecordStatusEntity> statusCaptor;

    @Captor
    private ArgumentCaptor<AuditLogEntity> auditCaptor;

    @Captor
    private ArgumentCaptor<DomainEventPayload> eventCaptor;

    private ApplicationService applicationService;

    @BeforeEach
    void setUp() {
        applicationService = new ApplicationServiceImpl(
                recordRepository,
                recordFieldValueRepository,
                recordStatusRepository,
                auditLogRepository,
                eventPublisher,
                templateContextResolver,
                recordQueryService
        );
    }

    @Test
    void createApplicationStoresRecordFieldsStatusAuditAndEvent() {
        when(templateContextResolver.resolveRuntimeContext(any(), any(), eq("application")))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "application", "saved"));

        CreateApplicationRequest request = new CreateApplicationRequest(
                "ws-001",
                "mod-001",
                "Acme",
                "Backend Engineer",
                "https://example.com/job",
                "Apply this week",
                "user-001",
                "corr-001"
        );

        ApplicationResponse response = applicationService.createApplication(request);

        verify(recordRepository).save(recordCaptor.capture());
        verify(recordFieldValueRepository, times(4)).save(fieldCaptor.capture());
        verify(recordStatusRepository).save(statusCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());

        RecordEntity savedRecord = recordCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(savedRecord, "workspaceId")).isEqualTo("ws-001");
        assertThat(ReflectionTestUtils.getField(savedRecord, "moduleInstanceId")).isEqualTo("mod-001");
        assertThat(ReflectionTestUtils.getField(savedRecord, "recordType")).isEqualTo("application");
        assertThat(ReflectionTestUtils.getField(savedRecord, "templateId")).isEqualTo("job-search");
        assertThat(ReflectionTestUtils.getField(savedRecord, "templateVersion")).isEqualTo(1);
        assertThat(ReflectionTestUtils.getField(savedRecord, "title")).isEqualTo("Backend Engineer @ Acme");

        List<RecordFieldValueEntity> savedFields = fieldCaptor.getAllValues();
        assertThat(savedFields)
                .extracting(field -> ReflectionTestUtils.getField(field, "fieldName"))
                .containsExactly("company", "role", "jobLink", "notes");
        assertThat(savedFields)
                .extracting(field -> ReflectionTestUtils.getField(field, "fieldValue"))
                .containsExactly("Acme", "Backend Engineer", "https://example.com/job", "Apply this week");

        RecordStatusEntity savedStatus = statusCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(savedStatus, "status")).isEqualTo("saved");
        assertThat(ReflectionTestUtils.getField(savedStatus, "actorId")).isEqualTo("user-001");

        AuditLogEntity auditLog = auditCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(auditLog, "action")).isEqualTo("application.created");
        assertThat(ReflectionTestUtils.getField(auditLog, "correlationId")).isEqualTo("corr-001");

        DomainEventPayload eventPayload = eventCaptor.getValue();
        assertThat(eventPayload.eventType()).isEqualTo("application.created");
        assertThat(eventPayload.eventVersion()).isEqualTo(1);
        assertThat(eventPayload.workspaceId()).isEqualTo("ws-001");
        assertThat(eventPayload.moduleInstanceId()).isEqualTo("mod-001");
        assertThat(eventPayload.recordType()).isEqualTo("application");
        assertThat(eventPayload.templateId()).isEqualTo("job-search");
        assertThat(eventPayload.actorId()).isEqualTo("user-001");
        assertThat(eventPayload.payload())
                .containsEntry("company", "Acme")
                .containsEntry("role", "Backend Engineer")
                .containsEntry("initialStatus", "saved");

        assertThat(response.applicationId()).isNotBlank();
        assertThat(response.publicId()).startsWith("APP-");
        assertThat(response.title()).isEqualTo("Backend Engineer @ Acme");
        assertThat(response.company()).isEqualTo("Acme");
        assertThat(response.role()).isEqualTo("Backend Engineer");
        assertThat(response.status()).isEqualTo("saved");
        assertThat(response.createdAt()).isNotNull();
    }

    @Test
    void createApplicationSkipsOptionalBlankFields() {
        when(templateContextResolver.resolveRuntimeContext(any(), any(), eq("application")))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "application", "saved"));

        CreateApplicationRequest request = new CreateApplicationRequest(
                "ws-001",
                "mod-001",
                "Globex",
                "Java Engineer",
                null,
                "   ",
                "user-001",
                "corr-002"
        );

        applicationService.createApplication(request);

        verify(recordFieldValueRepository, times(2)).save(any(RecordFieldValueEntity.class));
        verify(eventPublisher).publish(any(DomainEventPayload.class));
    }

    @Test
    void listApplicationsDelegatesToGenericRecordQueryService() {
        List<RecordListItemResponse> expected = List.of(new RecordListItemResponse(
                "app-001",
                "APP-001",
                "Backend Engineer @ Acme",
                "application",
                "saved",
                null,
                null,
                Map.of("company", "Acme", "role", "Backend Engineer")
        ));

        when(recordQueryService.listRecords("ws-001", "mod-001", "application")).thenReturn(expected);

        List<RecordListItemResponse> actual = applicationService.listApplications("ws-001", "mod-001");

        assertThat(actual).isEqualTo(expected);
        verify(recordQueryService).listRecords("ws-001", "mod-001", "application");
    }
}
