package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.trackflow.backend.module.runtime.application.impl.GenericRecordRuntimeServiceImpl;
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
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GenericRecordRuntimeServiceTest {

    private static final String AUTH_WORKSPACE_ID = "workspace-user-123";
    private static final String AUTH_MODULE_INSTANCE_ID = "module-user-456";
    private static final String AUTH_ACTOR_ID = "user-789";

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Mock
    private TemplateFieldRepository templateFieldRepository;

    @Mock
    private TemplateFieldOptionRepository templateFieldOptionRepository;

    @Mock
    private TemplateStatusRepository templateStatusRepository;

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private RecordFieldValueRepository recordFieldValueRepository;

    @Mock
    private RecordStatusRepository recordStatusRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private DomainEventRepository domainEventRepository;

    @Mock
    private EventPublisher eventPublisher;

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

    private GenericRecordRuntimeService genericRecordRuntimeService;

    @BeforeEach
    void setUp() {
        genericRecordRuntimeService = new GenericRecordRuntimeServiceImpl(
                templateDefinitionRepository,
                templateFieldRepository,
                templateFieldOptionRepository,
                templateStatusRepository,
                new TemplateDefinitionValidationService(),
                recordRepository,
                recordFieldValueRepository,
                recordStatusRepository,
                auditLogRepository,
                noteRepository,
                domainEventRepository,
                eventPublisher
        );
    }

    @Test
    void createGenericRuntimeRecordFromActiveTemplate() {
        stubActiveTemplate();

        GenericRuntimeRecordResponse response = genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of(
                        "name", "Trip to Japan",
                        "owner", "Martin",
                        "notes", "Spring travel planning",
                        "budget", 1500,
                        "startDate", "2026-09-10",
                        "link", "https://example.com/trip",
                        "category", "personal"
                        )
                )
        );

        verify(recordRepository).save(recordCaptor.capture());
        verify(recordFieldValueRepository, org.mockito.Mockito.times(7)).save(fieldCaptor.capture());
        verify(recordStatusRepository).save(statusCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());

        RecordEntity savedRecord = recordCaptor.getValue();
        assertThat(savedRecord.getWorkspaceId()).isEqualTo(AUTH_WORKSPACE_ID);
        assertThat(savedRecord.getModuleInstanceId()).isEqualTo(AUTH_MODULE_INSTANCE_ID);
        assertThat(savedRecord.getTemplateId()).isEqualTo("travel-planner");
        assertThat(savedRecord.getTemplateVersion()).isEqualTo(1);
        assertThat(savedRecord.getRecordType()).isEqualTo("travel-plan");

        assertThat(statusCaptor.getValue().getStatus()).isEqualTo("planned");
        assertThat(statusCaptor.getValue().getActorId()).isEqualTo(AUTH_ACTOR_ID);
        assertThat(auditCaptor.getValue().getWorkspaceId()).isEqualTo(AUTH_WORKSPACE_ID);
        assertThat(auditCaptor.getValue().getModuleInstanceId()).isEqualTo(AUTH_MODULE_INSTANCE_ID);
        assertThat(auditCaptor.getValue().getActorId()).isEqualTo(AUTH_ACTOR_ID);
        assertThat(response.templateId()).isEqualTo("travel-planner");
        assertThat(response.templateVersion()).isEqualTo(1);
        assertThat(response.recordType()).isEqualTo("travel-plan");
        assertThat(response.status()).isEqualTo("planned");
        assertThat(response.fieldValues())
                .containsEntry("name", "Trip to Japan")
                .containsEntry("budget", "1500")
                .containsEntry("startDate", "2026-09-10")
                .containsEntry("link", "https://example.com/trip")
                .containsEntry("category", "personal");

        assertThat(fieldCaptor.getAllValues())
                .extracting(RecordFieldValueEntity::getFieldName)
                .containsExactly("name", "owner", "notes", "startDate", "budget", "link", "category");
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("runtime.record_created");
        assertThat(eventCaptor.getValue().templateId()).isEqualTo("travel-planner");
        assertThat(eventCaptor.getValue().workspaceId()).isEqualTo(AUTH_WORKSPACE_ID);
        assertThat(eventCaptor.getValue().moduleInstanceId()).isEqualTo(AUTH_MODULE_INSTANCE_ID);
        assertThat(eventCaptor.getValue().actorId()).isEqualTo(AUTH_ACTOR_ID);
    }

    @Test
    void draftTemplateIsRejected() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "draft", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template is not runtime-usable in its current lifecycle state.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void archivedTemplateIsRejected() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "archived", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template is not runtime-usable in its current lifecycle state.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void missingRequiredFieldIsRejected() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("owner", "Martin")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Runtime record is missing required fields.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void requiredSelectFieldIsEnforced() {
        stubActiveTemplate(true);

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Runtime record is missing required fields.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void unsupportedFieldIsRejected() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "unknown", "value")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Runtime record contains unsupported fields.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void invalidFieldTypeIsRejected() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "budget", "not-a-number")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Runtime record contains invalid field values.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void invalidSelectOptionIsRejectedWithStructuredFieldError() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "travel-planner",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "category", "invalid-choice")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.code()).isEqualTo("invalid_select_option");
                    assertThat(exception.fieldErrors()).singleElement()
                            .satisfies(fieldError -> {
                                assertThat(fieldError.field()).isEqualTo("category");
                                assertThat(fieldError.message()).isEqualTo("Selected value is not allowed.");
                            });
                });

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void unknownTemplateIsRejected() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("missing"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.createRecord(
                "missing",
                new CreateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template not found.");

        verify(recordRepository, never()).save(any(RecordEntity.class));
    }

    @Test
    void listRuntimeRecordsReturnsActiveTemplateRecordsNewestFirst() {
        stubActiveTemplate();
        when(recordRepository.findByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndRecordTypeAndDeletedFalseOrderByCreatedAtDesc(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "travel-plan"
        )).thenReturn(List.of(
                new RecordEntity(
                        "record-new",
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        "travel-plan",
                        "travel-planner",
                        1,
                        "REC-200",
                        "Newest record",
                        AUTH_ACTOR_ID,
                        AUTH_ACTOR_ID,
                        false,
                        OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                        OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                        null
                ),
                new RecordEntity(
                        "record-old",
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        "travel-plan",
                        "travel-planner",
                        1,
                        "REC-100",
                        "Oldest record",
                        AUTH_ACTOR_ID,
                        AUTH_ACTOR_ID,
                        false,
                        OffsetDateTime.parse("2026-05-13T09:00:00Z"),
                        OffsetDateTime.parse("2026-05-13T09:00:00Z"),
                        null
                )
        ));
        when(recordFieldValueRepository.findByRecordIdIn(List.of("record-new", "record-old")))
                .thenReturn(List.of(
                        new RecordFieldValueEntity("field-1", "record-new", "name", "Trip to Japan", OffsetDateTime.parse("2026-05-13T11:00:00Z")),
                        new RecordFieldValueEntity("field-1b", "record-new", "category", "business", OffsetDateTime.parse("2026-05-13T11:00:00Z")),
                        new RecordFieldValueEntity("field-2", "record-old", "name", "Trip to Chile", OffsetDateTime.parse("2026-05-13T09:00:00Z"))
                ));
        when(recordStatusRepository.findByRecordIdInOrderByChangedAtDesc(List.of("record-new", "record-old")))
                .thenReturn(List.of(
                        new RecordStatusEntity("status-1", "record-new", "booked", OffsetDateTime.parse("2026-05-13T11:05:00Z"), AUTH_ACTOR_ID),
                        new RecordStatusEntity("status-2", "record-old", "planned", OffsetDateTime.parse("2026-05-13T09:05:00Z"), AUTH_ACTOR_ID)
                ));

        List<GenericRuntimeRecordSummaryResponse> response = genericRecordRuntimeService.listRecords(
                "travel-planner",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        );

        assertThat(response)
                .extracting(GenericRuntimeRecordSummaryResponse::publicId)
                .containsExactly("REC-200", "REC-100");
        assertThat(response.getFirst().status()).isEqualTo("booked");
        assertThat(response.getFirst().fieldValues())
                .containsEntry("name", "Trip to Japan")
                .containsEntry("category", "business");
    }

    @Test
    void listDraftTemplateIsRejected() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "draft", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.listRecords(
                "travel-planner",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template is not runtime-usable in its current lifecycle state.");
    }

    @Test
    void listArchivedTemplateIsRejected() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "archived", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.listRecords(
                "travel-planner",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template is not runtime-usable in its current lifecycle state.");
    }

    @Test
    void getRuntimeRecordReturnsActiveTemplateRecordDetail() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-200"
        )).thenReturn(Optional.of(
                new RecordEntity(
                        "record-new",
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        "travel-plan",
                        "travel-planner",
                        1,
                        "REC-200",
                        "Newest record",
                        AUTH_ACTOR_ID,
                        AUTH_ACTOR_ID,
                        false,
                        OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                        OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                        null
                )
        ));
        when(recordFieldValueRepository.findByRecordIdIn(List.of("record-new")))
                .thenReturn(List.of(
                        new RecordFieldValueEntity("field-1", "record-new", "name", "Trip to Japan", OffsetDateTime.parse("2026-05-13T11:00:00Z")),
                        new RecordFieldValueEntity("field-1b", "record-new", "category", "personal", OffsetDateTime.parse("2026-05-13T11:00:00Z")),
                        new RecordFieldValueEntity("field-2", "record-new", "owner", "Martin", OffsetDateTime.parse("2026-05-13T11:00:00Z"))
                ));
        when(recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc("record-new"))
                .thenReturn(Optional.of(
                        new RecordStatusEntity("status-1", "record-new", "booked", OffsetDateTime.parse("2026-05-13T11:05:00Z"), AUTH_ACTOR_ID)
                ));

        GenericRuntimeRecordSummaryResponse response = genericRecordRuntimeService.getRecord(
                "travel-planner",
                "REC-200",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        );

        assertThat(response.publicId()).isEqualTo("REC-200");
        assertThat(response.templateId()).isEqualTo("travel-planner");
        assertThat(response.status()).isEqualTo("booked");
        assertThat(response.fieldValues())
                .containsEntry("name", "Trip to Japan")
                .containsEntry("owner", "Martin")
                .containsEntry("category", "personal");
    }

    @Test
    void getRuntimeRecordRejectsMissingRecord() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.getRecord(
                "travel-planner",
                "REC-404",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Runtime record not found.");
    }

    @Test
    void getRuntimeRecordRejectsMismatchedTemplateAndPublicId() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-999"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.getRecord(
                "travel-planner",
                "REC-999",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Runtime record not found.");
    }

    @Test
    void getRuntimeRecordRejectsDraftTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "draft", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.getRecord(
                "travel-planner",
                "REC-200",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template is not runtime-usable in its current lifecycle state.");
    }

    @Test
    void getRuntimeRecordRejectsArchivedTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "archived", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.getRecord(
                "travel-planner",
                "REC-200",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .hasMessageContaining("Template is not runtime-usable in its current lifecycle state.");
    }

    @Test
    void changeRuntimeRecordStatusPersistsStatusHistoryAuditAndEvent() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-200"
        )).thenReturn(Optional.of(existingRuntimeRecord("record-new", "travel-planner", "travel-plan", "REC-200")));
        when(recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc("record-new"))
                .thenReturn(Optional.of(new RecordStatusEntity(
                        "status-current",
                        "record-new",
                        "planned",
                        OffsetDateTime.parse("2026-05-13T11:05:00Z"),
                        AUTH_ACTOR_ID
                )));
        when(recordFieldValueRepository.findByRecordIdIn(List.of("record-new")))
                .thenReturn(List.of(
                        new RecordFieldValueEntity("field-1", "record-new", "name", "Trip to Japan", OffsetDateTime.parse("2026-05-13T11:00:00Z"))
                ));

        GenericRuntimeRecordSummaryResponse response = genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-200",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "booked"
                )
        );

        verify(recordRepository).save(recordCaptor.capture());
        verify(recordStatusRepository).save(statusCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());

        assertThat(response.publicId()).isEqualTo("REC-200");
        assertThat(response.status()).isEqualTo("booked");
        assertThat(response.fieldValues()).containsEntry("name", "Trip to Japan");
        assertThat(recordCaptor.getValue().getUpdatedAt()).isAfter(recordCaptor.getValue().getCreatedAt());
        assertThat(statusCaptor.getValue().getStatus()).isEqualTo("booked");
        assertThat(statusCaptor.getValue().getActorId()).isEqualTo(AUTH_ACTOR_ID);
        assertThat(auditCaptor.getValue().getAction()).isEqualTo("runtime.status_changed");
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("runtime.status_changed");
        assertThat(eventCaptor.getValue().templateId()).isEqualTo("travel-planner");
        assertThat(eventCaptor.getValue().payload())
                .containsEntry("previousStatus", "planned")
                .containsEntry("newStatus", "booked")
                .containsEntry("publicId", "REC-200");
    }

    @Test
    void changeRuntimeRecordStatusRejectsInvalidStatus() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-200",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "cancelled"
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("invalid_runtime_status"));

        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
        verify(eventPublisher, never()).publish(any(DomainEventPayload.class));
    }

    @Test
    void changeRuntimeRecordStatusRejectsMissingStatus() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-200",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        " "
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_status_missing"));

        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
    }

    @Test
    void changeRuntimeRecordStatusRejectsMissingRecord() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-404",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "booked"
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
    }

    @Test
    void changeRuntimeRecordStatusRejectsTemplateMismatch() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-999"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-999",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "booked"
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
    }

    @Test
    void changeRuntimeRecordStatusRejectsInactiveTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "draft", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-200",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "booked"
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("template_not_active"));

        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
    }

    @Test
    void updateRuntimeRecordReplacesFieldValuesAndPreservesStatus() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-200"
        )).thenReturn(Optional.of(existingRuntimeRecord("record-new", "travel-planner", "travel-plan", "REC-200")));
        when(recordStatusRepository.findFirstByRecordIdOrderByChangedAtDesc("record-new"))
                .thenReturn(Optional.of(new RecordStatusEntity(
                        "status-current",
                        "record-new",
                        "booked",
                        OffsetDateTime.parse("2026-05-13T11:05:00Z"),
                        AUTH_ACTOR_ID
                )));

        GenericRuntimeRecordSummaryResponse response = genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of(
                                "name", "Trip to Mendoza",
                                "owner", "Martin",
                                "notes", "Updated after call.",
                                "budget", "2500",
                                "startDate", "2026-10-10",
                                "link", "https://example.com/mendoza",
                                "category", "business"
                        )
                )
        );

        verify(recordFieldValueRepository).deleteByRecordId("record-new");
        verify(recordFieldValueRepository, org.mockito.Mockito.times(7)).save(fieldCaptor.capture());
        verify(recordRepository).save(recordCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());
        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));

        assertThat(response.status()).isEqualTo("booked");
        assertThat(response.fieldValues())
                .containsEntry("name", "Trip to Mendoza")
                .containsEntry("category", "business");
        assertThat(fieldCaptor.getAllValues())
                .extracting(RecordFieldValueEntity::getFieldName)
                .containsExactly("name", "owner", "notes", "startDate", "budget", "link", "category");
        assertThat(auditCaptor.getValue().getAction()).isEqualTo("runtime.record_updated");
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("runtime.record_updated");
        assertThat(eventCaptor.getValue().payload()).containsKey("changedFields");
    }

    @Test
    void updateRuntimeRecordRejectsInvalidFieldValue() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "budget", "not-a-number")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_invalid_field_value"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsMissingRequiredField() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("owner", "Martin")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("missing_required_field"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsUnsupportedField() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "unknown", "value")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("unsupported_runtime_field"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsProtectedField() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "status", "booked")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_field_not_editable"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsOwnershipFieldMutation() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "ownedBy", "another-user")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_field_not_editable"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordPreservesSelectValidation() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan", "category", "invalid-choice")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("invalid_select_option"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsMissingRecord() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-404",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsTemplateMismatch() {
        stubActiveTemplate();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-999"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-999",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateRuntimeRecordRejectsInactiveTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "draft", false)));

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("template_not_active"));

        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void runtimeTimelineReturnsCreatedStatusAndNoteItemsOldestFirst() {
        stubActiveTemplateDefinition();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-200"
        )).thenReturn(Optional.of(existingRuntimeRecord("record-new", "travel-planner", "travel-plan", "REC-200")));
        when(domainEventRepository.findByRecordIdOrderByOccurredAtDesc("record-new")).thenReturn(List.of(
            runtimeStatusChangedEvent(),
            runtimeRecordUpdatedEvent(),
            runtimeRecordCreatedEvent()
        ));
        when(noteRepository.findByRecordIdOrderByCreatedAtDesc("record-new")).thenReturn(List.of(
                new NoteEntity(
                        "note-1",
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        "record-new",
                        "Flight booked for June.",
                        AUTH_ACTOR_ID,
                        OffsetDateTime.parse("2026-05-13T11:20:00Z")
                )
        ));

        List<GenericRuntimeTimelineItemResponse> response = genericRecordRuntimeService.getTimeline(
                "travel-planner",
                "REC-200",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        );

        assertThat(response)
                .extracting(GenericRuntimeTimelineItemResponse::type)
                .containsExactly("runtime_record_created", "runtime_status_changed", "runtime_record_updated", "runtime_note_added");
        assertThat(response.get(1).message()).isEqualTo("Changed status: planned -> booked");
        assertThat(response.get(1).metadata())
                .containsEntry("previousStatus", "planned")
                .containsEntry("newStatus", "booked");
        assertThat(response.get(2).message()).isEqualTo("Updated runtime record fields.");
        assertThat(response.get(3).message()).contains("Flight booked for June.");
    }

    @Test
    void runtimeNoteCreationPersistsNoteAuditAndEvent() {
        stubActiveTemplateDefinition();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-200"
        )).thenReturn(Optional.of(existingRuntimeRecord("record-new", "travel-planner", "travel-plan", "REC-200")));

        GenericRuntimeTimelineItemResponse response = genericRecordRuntimeService.addNote(
                "travel-planner",
                "REC-200",
                new CreateGenericRuntimeNoteRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "  Flight booked for June.  "
                )
        );

        verify(noteRepository).save(org.mockito.ArgumentMatchers.any(NoteEntity.class));
        verify(recordRepository).save(recordCaptor.capture());
        verify(auditLogRepository).save(auditCaptor.capture());
        verify(eventPublisher).publish(eventCaptor.capture());

        assertThat(response.type()).isEqualTo("runtime_note_added");
        assertThat(response.actor()).isEqualTo(AUTH_ACTOR_ID);
        assertThat(response.message()).contains("Flight booked for June.");
        assertThat(recordCaptor.getValue().getUpdatedAt()).isAfter(recordCaptor.getValue().getCreatedAt());
        assertThat(auditCaptor.getValue().getAction()).isEqualTo("runtime.note_added");
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("runtime.note_added");
        assertThat(eventCaptor.getValue().payload()).containsEntry("publicId", "REC-200");
    }

    @Test
    void emptyRuntimeNoteIsRejectedWithStructuredError() {
        stubActiveTemplateDefinition();

        assertThatThrownBy(() -> genericRecordRuntimeService.addNote(
                "travel-planner",
                "REC-200",
                new CreateGenericRuntimeNoteRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        " "
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_note_required"));

        verify(noteRepository, never()).save(any(NoteEntity.class));
    }

    @Test
    void oversizedRuntimeNoteIsRejectedWithStructuredError() {
        stubActiveTemplateDefinition();

        assertThatThrownBy(() -> genericRecordRuntimeService.addNote(
                "travel-planner",
                "REC-200",
                new CreateGenericRuntimeNoteRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "a".repeat(2001)
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_note_too_long"));

        verify(noteRepository, never()).save(any(NoteEntity.class));
    }


    @Test
    void statusChangeDoesNotMutateRecordOutsideRuntimeContext() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.changeStatus(
                "travel-planner",
                "REC-404",
                new ChangeGenericRuntimeRecordStatusRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "booked"
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordRepository).findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        );
        verify(recordStatusRepository, never()).save(any(RecordStatusEntity.class));
        verify(auditLogRepository, never()).save(any(AuditLogEntity.class));
        verify(eventPublisher, never()).publish(any(DomainEventPayload.class));
    }

    @Test
    void updateDoesNotMutateRecordOutsideRuntimeContext() {
        stubActiveTemplate();

        assertThatThrownBy(() -> genericRecordRuntimeService.updateRecord(
                "travel-planner",
                "REC-404",
                new UpdateGenericRuntimeRecordRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        Map.of("name", "Trip to Japan")
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordRepository).findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        );
        verify(recordFieldValueRepository, never()).deleteByRecordId(org.mockito.ArgumentMatchers.anyString());
        verify(recordRepository, never()).save(any(RecordEntity.class));
        verify(auditLogRepository, never()).save(any(AuditLogEntity.class));
        verify(eventPublisher, never()).publish(any(DomainEventPayload.class));
    }

    @Test
    void noteCreationDoesNotMutateRecordOutsideRuntimeContext() {
        stubActiveTemplateDefinition();

        assertThatThrownBy(() -> genericRecordRuntimeService.addNote(
                "travel-planner",
                "REC-404",
                new CreateGenericRuntimeNoteRequest(
                        AUTH_WORKSPACE_ID,
                        AUTH_MODULE_INSTANCE_ID,
                        AUTH_ACTOR_ID,
                        "Context-safe note"
                )
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));

        verify(recordRepository).findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        );
        verify(noteRepository, never()).save(any(NoteEntity.class));
        verify(recordRepository, never()).save(any(RecordEntity.class));
        verify(auditLogRepository, never()).save(any(AuditLogEntity.class));
        verify(eventPublisher, never()).publish(any(DomainEventPayload.class));
    }

    @Test
    void runtimeTimelineRejectsMissingRecord() {
        stubActiveTemplateDefinition();
        when(recordRepository.findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "travel-planner",
                "REC-404"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> genericRecordRuntimeService.getTimeline(
                "travel-planner",
                "REC-404",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> assertThat(((RuntimeApiException) error).code()).isEqualTo("runtime_record_not_found"));
    }

    private void stubActiveTemplate() {
        stubActiveTemplate(false);
    }

    private void stubActiveTemplateDefinition() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "active", true)));
    }

    private void stubActiveTemplate(boolean requiredCategory) {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(templateDefinition("travel-planner", "active", true)));
        List<TemplateFieldEntity> fields = List.of(
                new TemplateFieldEntity("field-name", "tpl-travel-planner-v1", "name", "Name", "text", true, 1),
                new TemplateFieldEntity("field-owner", "tpl-travel-planner-v1", "owner", "Owner", "text", false, 2),
                new TemplateFieldEntity("field-notes", "tpl-travel-planner-v1", "notes", "Notes", "textarea", false, 3),
                new TemplateFieldEntity("field-start-date", "tpl-travel-planner-v1", "startDate", "Start Date", "date", false, 4),
                new TemplateFieldEntity("field-budget", "tpl-travel-planner-v1", "budget", "Budget", "number", false, 5),
                new TemplateFieldEntity("field-link", "tpl-travel-planner-v1", "link", "Link", "url", false, 6),
                new TemplateFieldEntity("field-category", "tpl-travel-planner-v1", "category", "Category", "select", requiredCategory, 7)
        );
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-travel-planner-v1"))
                .thenReturn(fields);
        when(templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(
                List.of(
                        "field-name",
                        "field-owner",
                        "field-notes",
                        "field-start-date",
                        "field-budget",
                        "field-link",
                        "field-category"
                )
        )).thenReturn(List.of(
                new TemplateFieldOptionEntity("field-category-option-personal", "field-category", "personal", "Personal", 1),
                new TemplateFieldOptionEntity("field-category-option-business", "field-category", "business", "Business", 2)
        ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-travel-planner-v1"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-travel-planner-v1", "planned", "Planned", 1),
                        new TemplateStatusEntity("status-booked", "tpl-travel-planner-v1", "booked", "Booked", 2)
                ));
    }

    private TemplateDefinitionEntity templateDefinition(String templateId, String lifecycleStatus, boolean active) {
        return new TemplateDefinitionEntity(
                "tpl-" + templateId + "-v1",
                templateId,
                1,
                "Travel Planner",
                "Plan travel.",
                "travel-plan",
                "planned",
                false,
                active,
                lifecycleStatus,
                LocalDateTime.parse("2026-05-13T10:00:00"),
                LocalDateTime.parse("2026-05-13T10:00:00")
        );
    }

    private RecordEntity existingRuntimeRecord(String recordId, String templateId, String recordType, String publicId) {
        return new RecordEntity(
                recordId,
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                recordType,
                templateId,
                1,
                publicId,
                "Existing record",
                AUTH_ACTOR_ID,
                AUTH_ACTOR_ID,
                false,
                OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                null
        );
    }

    private DomainEventEntity runtimeRecordCreatedEvent() {
        return new DomainEventEntity(
                "event-created",
                "runtime.record_created",
                1,
                OffsetDateTime.parse("2026-05-13T11:00:00Z"),
                "trackflow-backend",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "record-new",
                "travel-plan",
                "corr-created",
                "cmd-created",
                "travel-planner",
                AUTH_ACTOR_ID,
                Map.of("publicId", "REC-200")
        );
    }

    private DomainEventEntity runtimeStatusChangedEvent() {
        return new DomainEventEntity(
                "event-status",
                "runtime.status_changed",
                1,
                OffsetDateTime.parse("2026-05-13T11:10:00Z"),
                "trackflow-backend",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "record-new",
                "travel-plan",
                "corr-status",
                "cmd-status",
                "travel-planner",
                AUTH_ACTOR_ID,
                Map.of(
                        "publicId", "REC-200",
                        "previousStatus", "planned",
                        "newStatus", "booked"
                )
        );
    }

    private DomainEventEntity runtimeRecordUpdatedEvent() {
        return new DomainEventEntity(
                "event-updated",
                "runtime.record_updated",
                1,
                OffsetDateTime.parse("2026-05-13T11:15:00Z"),
                "trackflow-backend",
                AUTH_WORKSPACE_ID,
                AUTH_MODULE_INSTANCE_ID,
                "record-new",
                "travel-plan",
                "corr-updated",
                "cmd-updated",
                "travel-planner",
                AUTH_ACTOR_ID,
                Map.of(
                        "publicId", "REC-200",
                        "changedFields", List.of("name", "notes")
                )
        );
    }
}
