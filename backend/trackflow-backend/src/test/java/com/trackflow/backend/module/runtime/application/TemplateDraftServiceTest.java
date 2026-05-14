package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.api.CreateTemplateDraftFieldRequest;
import com.trackflow.backend.module.runtime.api.CreateTemplateDraftRequest;
import com.trackflow.backend.module.runtime.api.CreateTemplateDraftStatusRequest;
import com.trackflow.backend.module.runtime.api.TemplateDraftFieldResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplateDraftStatusResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TemplateDraftServiceTest {

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Mock
    private TemplateFieldRepository templateFieldRepository;

    @Mock
    private TemplateFieldOptionRepository templateFieldOptionRepository;

    @Mock
    private TemplateStatusRepository templateStatusRepository;

    @Captor
    private ArgumentCaptor<TemplateDefinitionEntity> definitionCaptor;

    @Captor
    private ArgumentCaptor<List<TemplateFieldEntity>> fieldsCaptor;

    @Captor
    private ArgumentCaptor<List<TemplateStatusEntity>> statusesCaptor;

    private TemplateDraftService templateDraftService;

    @BeforeEach
    void setUp() {
        templateDraftService = new TemplateDraftService(
                templateDefinitionRepository,
                templateFieldRepository,
                templateFieldOptionRepository,
                templateStatusRepository,
                new TemplateDefinitionValidationService()
        );

        lenient().when(templateDefinitionRepository.save(any(TemplateDefinitionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(templateFieldRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(templateFieldOptionRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(anyList()))
                .thenReturn(List.of());
        lenient().when(templateStatusRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createDraftTemplateSucceedsWithValidDraftRequest() {
        when(templateDefinitionRepository.existsByTemplateId("reading-list")).thenReturn(false);

        TemplateDraftResponse response = templateDraftService.createDraft(validDraftRequest());

        verify(templateDefinitionRepository).save(definitionCaptor.capture());
        verify(templateFieldRepository).saveAll(fieldsCaptor.capture());
        verify(templateStatusRepository).saveAll(statusesCaptor.capture());

        assertThat(definitionCaptor.getValue().getLifecycleStatus()).isEqualTo("draft");
        assertThat(definitionCaptor.getValue().isActive()).isFalse();
        assertThat(definitionCaptor.getValue().isSystemDefined()).isFalse();
        assertThat(response.templateId()).isEqualTo("reading-list");
        assertThat(response.templateVersion()).isEqualTo(1);
        assertThat(response.lifecycleStatus()).isEqualTo("draft");
        assertThat(response.fields()).hasSize(2);
        assertThat(response.statuses()).hasSize(2);
    }

    @Test
    void createDraftAllowsIncompleteMetadata() {
        when(templateDefinitionRepository.existsByTemplateId("reading-list")).thenReturn(false);

        TemplateDraftResponse response = templateDraftService.createDraft(new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "Keep track of books to read.",
                "reading",
                null,
                List.of(),
                List.of()
        ));

        assertThat(response.lifecycleStatus()).isEqualTo("draft");
        assertThat(response.fields()).isEmpty();
        assertThat(response.statuses()).isEmpty();
        assertThat(response.initialStatus()).isEmpty();
    }

    @Test
    void createDraftRejectsDuplicateTemplateId() {
        when(templateDefinitionRepository.existsByTemplateId("job-search")).thenReturn(true);

        assertThatThrownBy(() -> templateDraftService.createDraft(new CreateTemplateDraftRequest(
                "job-search",
                "Job Search Draft",
                "Should fail.",
                "application",
                "saved",
                List.of(),
                List.of()
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template ID already exists and cannot be reused in this wave: job-search");
    }

    @Test
    void createDraftRejectsReservedFieldKey() {
        when(templateDefinitionRepository.existsByTemplateId("reading-list")).thenReturn(false);

        assertThatThrownBy(() -> templateDraftService.createDraft(new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "",
                "reading",
                "",
                List.of(new CreateTemplateDraftFieldRequest("status", "Status", "text", true, 1, List.of())),
                List.of()
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Reserved field keys are not allowed.");
    }

    @Test
    void createDraftRejectsUnsupportedFieldType() {
        when(templateDefinitionRepository.existsByTemplateId("reading-list")).thenReturn(false);

        assertThatThrownBy(() -> templateDraftService.createDraft(new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "",
                "reading",
                "",
                List.of(new CreateTemplateDraftFieldRequest("title", "Title", "formula", true, 1, List.of())),
                List.of()
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unsupported field type: formula");
    }

    @Test
    void createDraftRejectsDuplicateFieldKeys() {
        when(templateDefinitionRepository.existsByTemplateId("reading-list")).thenReturn(false);

        assertThatThrownBy(() -> templateDraftService.createDraft(new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "",
                "reading",
                "",
                List.of(
                        new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of()),
                        new CreateTemplateDraftFieldRequest("title", "Title Again", "text", false, 2, List.of())
                ),
                List.of()
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Duplicate field keys are not allowed.");
    }

    @Test
    void createDraftRejectsDuplicateStatusValues() {
        when(templateDefinitionRepository.existsByTemplateId("reading-list")).thenReturn(false);

        assertThatThrownBy(() -> templateDraftService.createDraft(new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "",
                "reading",
                "planned",
                List.of(),
                List.of(
                        new CreateTemplateDraftStatusRequest("planned", "Planned", 1),
                        new CreateTemplateDraftStatusRequest("planned", "Planned Again", 2)
                )
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Duplicate status values are not allowed.");
    }

    @Test
    void createdDraftCanBeReadByTemplateId() {
        TemplateDefinitionEntity draftDefinition = new TemplateDefinitionEntity(
                "tpl-draft-001",
                "reading-list",
                1,
                "Reading List",
                "Keep track of books to read.",
                "reading",
                "",
                false,
                false,
                "draft",
                LocalDateTime.parse("2026-05-12T10:00:00"),
                LocalDateTime.parse("2026-05-12T10:00:00")
        );

        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusOrderByTemplateVersionDesc(
                "reading-list",
                "draft"
        )).thenReturn(Optional.of(draftDefinition));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-001"))
                .thenReturn(List.of(new TemplateFieldEntity(
                        "field-title",
                        "tpl-draft-001",
                        "title",
                        "Title",
                        "text",
                        true,
                        1
                )));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-001"))
                .thenReturn(List.of());

        TemplateDraftResponse response = templateDraftService.getDraft("reading-list");

        assertThat(response.templateId()).isEqualTo("reading-list");
        assertThat(response.lifecycleStatus()).isEqualTo("draft");
        assertThat(response.fields()).hasSize(1);
    }

    @Test
    void updateDraftSucceedsForDraftTemplate() {
        TemplateDefinitionEntity draftDefinition = draftDefinition();
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition));

        TemplateDraftResponse response = templateDraftService.updateDraft(
                "reading-list",
                new CreateTemplateDraftRequest(
                        "reading-list",
                        "Reading List Updated",
                        "Updated description.",
                        "reading",
                        "planned",
                        List.of(new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of())),
                        List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
                )
        );

        InOrder fieldOrder = Mockito.inOrder(templateFieldRepository);
        fieldOrder.verify(templateFieldRepository).deleteByTemplateDefinitionId("tpl-draft-001");
        fieldOrder.verify(templateFieldRepository).flush();
        fieldOrder.verify(templateFieldRepository).saveAll(fieldsCaptor.capture());

        InOrder statusOrder = Mockito.inOrder(templateStatusRepository);
        statusOrder.verify(templateStatusRepository).deleteByTemplateDefinitionId("tpl-draft-001");
        statusOrder.verify(templateStatusRepository).flush();
        statusOrder.verify(templateStatusRepository).saveAll(statusesCaptor.capture());

        assertThat(response.name()).isEqualTo("Reading List Updated");
        assertThat(response.lifecycleStatus()).isEqualTo("draft");
        assertThat(fieldsCaptor.getValue())
                .extracting(TemplateFieldEntity::getFieldKey)
                .containsExactly("title");
        assertThat(statusesCaptor.getValue())
                .extracting(TemplateStatusEntity::getStatusValue)
                .containsExactly("planned");
    }

    @Test
    void updateDraftReplacesExistingFieldKeyWithoutDuplicatingIt() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition()));

        TemplateDraftResponse response = templateDraftService.updateDraft(
                "reading-list",
                new CreateTemplateDraftRequest(
                        "reading-list",
                        "Reading List Updated",
                        "Updated description.",
                        "reading",
                        "planned",
                        List.of(new CreateTemplateDraftFieldRequest("title", "Updated Title", "text", true, 1, List.of())),
                        List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
                )
        );

        verify(templateFieldRepository).deleteByTemplateDefinitionId("tpl-draft-001");
        verify(templateFieldRepository).flush();
        verify(templateFieldRepository).saveAll(fieldsCaptor.capture());

        assertThat(response.fields()).hasSize(1);
        assertThat(response.fields().getFirst().fieldKey()).isEqualTo("title");
        assertThat(response.fields().getFirst().label()).isEqualTo("Updated Title");
        assertThat(fieldsCaptor.getValue())
                .extracting(TemplateFieldEntity::getFieldKey)
                .containsExactly("title");
    }

    @Test
    void updateDraftReplacesExistingStatusValueWithoutDuplicatingIt() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition()));

        TemplateDraftResponse response = templateDraftService.updateDraft(
                "reading-list",
                new CreateTemplateDraftRequest(
                        "reading-list",
                        "Reading List Updated",
                        "Updated description.",
                        "reading",
                        "planned",
                        List.of(new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of())),
                        List.of(new CreateTemplateDraftStatusRequest("planned", "Ready", 1))
                )
        );

        verify(templateStatusRepository).deleteByTemplateDefinitionId("tpl-draft-001");
        verify(templateStatusRepository).flush();
        verify(templateStatusRepository).saveAll(statusesCaptor.capture());

        assertThat(response.statuses()).hasSize(1);
        assertThat(response.statuses().getFirst().statusValue()).isEqualTo("planned");
        assertThat(response.statuses().getFirst().label()).isEqualTo("Ready");
        assertThat(statusesCaptor.getValue())
                .extracting(TemplateStatusEntity::getStatusValue)
                .containsExactly("planned");
    }

    @Test
    void updateDraftCanRemoveField() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition()));

        TemplateDraftResponse response = templateDraftService.updateDraft(
                "reading-list",
                new CreateTemplateDraftRequest(
                        "reading-list",
                        "Reading List Updated",
                        "Updated description.",
                        "reading",
                        "planned",
                        List.of(new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of())),
                        List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
                )
        );

        verify(templateFieldRepository).deleteByTemplateDefinitionId("tpl-draft-001");
        verify(templateFieldRepository).flush();
        verify(templateFieldRepository).saveAll(fieldsCaptor.capture());

        assertThat(response.fields())
                .extracting(TemplateDraftFieldResponse::fieldKey)
                .containsExactly("title");
        assertThat(fieldsCaptor.getValue()).hasSize(1);
    }

    @Test
    void updateDraftCanRemoveStatus() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition()));

        TemplateDraftResponse response = templateDraftService.updateDraft(
                "reading-list",
                new CreateTemplateDraftRequest(
                        "reading-list",
                        "Reading List Updated",
                        "Updated description.",
                        "reading",
                        "planned",
                        List.of(new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of())),
                        List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
                )
        );

        verify(templateStatusRepository).deleteByTemplateDefinitionId("tpl-draft-001");
        verify(templateStatusRepository).flush();
        verify(templateStatusRepository).saveAll(statusesCaptor.capture());

        assertThat(response.statuses())
                .extracting(TemplateDraftStatusResponse::statusValue)
                .containsExactly("planned");
        assertThat(statusesCaptor.getValue()).hasSize(1);
    }

    @Test
    void updateDraftRejectsDuplicateFieldKeysBeforeReplacingChildren() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition()));

        assertThatThrownBy(() -> templateDraftService.updateDraft("reading-list", new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "",
                "reading",
                "planned",
                List.of(
                        new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of()),
                        new CreateTemplateDraftFieldRequest("title", "Title Again", "text", false, 2, List.of())
                ),
                List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Duplicate field keys are not allowed.");

        verify(templateFieldRepository, never()).deleteByTemplateDefinitionId("tpl-draft-001");
        verify(templateStatusRepository, never()).deleteByTemplateDefinitionId("tpl-draft-001");
    }

    @Test
    void updateDraftRejectsDuplicateStatusValuesBeforeReplacingChildren() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draftDefinition()));

        assertThatThrownBy(() -> templateDraftService.updateDraft("reading-list", new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "",
                "reading",
                "planned",
                List.of(new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of())),
                List.of(
                        new CreateTemplateDraftStatusRequest("planned", "Planned", 1),
                        new CreateTemplateDraftStatusRequest("planned", "Planned Again", 2)
                )
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Duplicate status values are not allowed.");

        verify(templateFieldRepository, never()).deleteByTemplateDefinitionId("tpl-draft-001");
        verify(templateStatusRepository, never()).deleteByTemplateDefinitionId("tpl-draft-001");
    }

    @Test
    void updateActiveTemplateIsRejected() {
        TemplateDefinitionEntity activeDefinition = new TemplateDefinitionEntity(
                "tpl-job-search-v1",
                "job-search",
                1,
                "Job Search",
                "Track job applications through statuses, notes, and timeline events.",
                "application",
                "saved",
                true,
                true,
                "active",
                LocalDateTime.parse("2026-05-12T10:00:00"),
                LocalDateTime.parse("2026-05-12T10:00:00")
        );
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(activeDefinition));

        assertThatThrownBy(() -> templateDraftService.updateDraft("job-search", validDraftRequest()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Only draft templates are editable.");

        verify(templateFieldRepository, never()).deleteByTemplateDefinitionId("tpl-job-search-v1");
        verify(templateStatusRepository, never()).deleteByTemplateDefinitionId("tpl-job-search-v1");
    }

    @Test
    void updateProjectTrackerActiveTemplateIsRejected() {
        TemplateDefinitionEntity activeDefinition = new TemplateDefinitionEntity(
                "tpl-project-tracker-v1",
                "project-tracker",
                1,
                "Project Tracker",
                "Track lightweight projects.",
                "project",
                "planned",
                true,
                true,
                "active",
                LocalDateTime.parse("2026-05-12T10:00:00"),
                LocalDateTime.parse("2026-05-12T10:00:00")
        );
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("project-tracker"))
                .thenReturn(Optional.of(activeDefinition));

        assertThatThrownBy(() -> templateDraftService.updateDraft("project-tracker", new CreateTemplateDraftRequest(
                "project-tracker",
                "Project Tracker",
                "",
                "project",
                "planned",
                List.of(new CreateTemplateDraftFieldRequest("name", "Name", "text", true, 1, List.of())),
                List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Only draft templates are editable.");

        verify(templateFieldRepository, never()).deleteByTemplateDefinitionId("tpl-project-tracker-v1");
        verify(templateStatusRepository, never()).deleteByTemplateDefinitionId("tpl-project-tracker-v1");
    }

    @Test
    void updateArchivedTemplateIsRejected() {
        TemplateDefinitionEntity archivedDefinition = new TemplateDefinitionEntity(
                "tpl-archived-v1",
                "archived-template",
                1,
                "Archived Template",
                "Historical template.",
                "application",
                "saved",
                false,
                false,
                "archived",
                LocalDateTime.parse("2026-05-12T10:00:00"),
                LocalDateTime.parse("2026-05-12T10:00:00")
        );
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("archived-template"))
                .thenReturn(Optional.of(archivedDefinition));

        assertThatThrownBy(() -> templateDraftService.updateDraft("archived-template", new CreateTemplateDraftRequest(
                "archived-template",
                "Archived Template",
                "",
                "application",
                "saved",
                List.of(new CreateTemplateDraftFieldRequest("company", "Company", "text", true, 1, List.of())),
                List.of(new CreateTemplateDraftStatusRequest("saved", "Saved", 1))
        )))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Only draft templates are editable.");

        verify(templateFieldRepository, never()).deleteByTemplateDefinitionId("tpl-archived-v1");
        verify(templateStatusRepository, never()).deleteByTemplateDefinitionId("tpl-archived-v1");
    }

    private TemplateDefinitionEntity draftDefinition() {
        return new TemplateDefinitionEntity(
                "tpl-draft-001",
                "reading-list",
                1,
                "Reading List",
                "Keep track of books to read.",
                "reading",
                "",
                false,
                false,
                "draft",
                LocalDateTime.parse("2026-05-12T10:00:00"),
                LocalDateTime.parse("2026-05-12T10:00:00")
        );
    }

    private CreateTemplateDraftRequest validDraftRequest() {
        return new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "Keep track of books to read.",
                "reading",
                "planned",
                List.of(
                        new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of()),
                        new CreateTemplateDraftFieldRequest("url", "URL", "url", false, 2, List.of())
                ),
                List.of(
                        new CreateTemplateDraftStatusRequest("planned", "Planned", 1),
                        new CreateTemplateDraftStatusRequest("done", "Done", 2)
                )
        );
    }
}
