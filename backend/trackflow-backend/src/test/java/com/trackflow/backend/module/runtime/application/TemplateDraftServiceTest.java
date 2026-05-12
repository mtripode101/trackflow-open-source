package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.api.CreateTemplateDraftFieldRequest;
import com.trackflow.backend.module.runtime.api.CreateTemplateDraftRequest;
import com.trackflow.backend.module.runtime.api.CreateTemplateDraftStatusRequest;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TemplateDraftServiceTest {

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Mock
    private TemplateFieldRepository templateFieldRepository;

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
                templateStatusRepository,
                new TemplateDefinitionValidationService()
        );

        lenient().when(templateDefinitionRepository.save(any(TemplateDefinitionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(templateFieldRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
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
                List.of(new CreateTemplateDraftFieldRequest("status", "Status", "text", true, 1)),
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
                List.of(new CreateTemplateDraftFieldRequest("title", "Title", "formula", true, 1)),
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
                        new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1),
                        new CreateTemplateDraftFieldRequest("title", "Title Again", "text", false, 2)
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

    private CreateTemplateDraftRequest validDraftRequest() {
        return new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List",
                "Keep track of books to read.",
                "reading",
                "planned",
                List.of(
                        new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1),
                        new CreateTemplateDraftFieldRequest("url", "URL", "url", false, 2)
                ),
                List.of(
                        new CreateTemplateDraftStatusRequest("planned", "Planned", 1),
                        new CreateTemplateDraftStatusRequest("done", "Done", 2)
                )
        );
    }
}
