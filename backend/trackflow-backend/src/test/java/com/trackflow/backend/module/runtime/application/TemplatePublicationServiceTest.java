package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.api.TemplatePublicationResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationResultResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionEntity;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TemplatePublicationServiceTest {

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

    private TemplatePublicationService templatePublicationService;

    @BeforeEach
    void setUp() {
        templatePublicationService = new TemplatePublicationService(
                templateDefinitionRepository,
                templateFieldRepository,
                templateFieldOptionRepository,
                templateStatusRepository,
                new TemplateDefinitionValidationService()
        );

        lenient().when(templateDefinitionRepository.save(any(TemplateDefinitionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(any()))
                .thenReturn(List.of());
    }

    @Test
    void validDraftPublishesSuccessfully() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-title", "tpl-draft-reading-list", "title", "Title", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        verify(templateDefinitionRepository).save(definitionCaptor.capture());
        assertThat(response.published()).isTrue();
        assertThat(response.validation().valid()).isTrue();
        assertThat(response.template().lifecycleStatus()).isEqualTo("active");
        assertThat(definitionCaptor.getValue().getLifecycleStatus()).isEqualTo("active");
        assertThat(definitionCaptor.getValue().isActive()).isTrue();
    }

    @Test
    void publishedTemplateBecomesRuntimeResolvableByActiveFiltering() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-title", "tpl-draft-reading-list", "title", "Title", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.template().templateId()).isEqualTo("reading-list");
        assertThat(response.template().initialStatus()).isEqualTo("planned");
        assertThat(response.template().recordType()).isEqualTo("reading");
    }

    @Test
    void invalidDraftPublishReturnsStructuredValidationErrors() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of());
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of());

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().valid()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code() + ":" + error.field())
                .contains("initial_status_missing:initialStatus", "missing_fields:fields", "missing_statuses:statuses");
    }

    @Test
    void validateDraftReturnsStructuredErrorsForInvalidInitialStatus() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "missing");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-title", "tpl-draft-reading-list", "title", "Title", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplateValidationResultResponse response = templatePublicationService.validateDraftForPublication("reading-list");

        assertThat(response.valid()).isFalse();
        assertThat(response.errors())
                .extracting(error -> error.code())
                .contains("initial_status_not_found");
    }

    @Test
    void publishRejectsDuplicateFieldKeys() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-title-1", "tpl-draft-reading-list", "title", "Title", "text", true, 1),
                        new TemplateFieldEntity("field-title-2", "tpl-draft-reading-list", "title", "Title Again", "text", false, 2)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("duplicate_field_key");
    }

    @Test
    void publishRejectsDuplicateStatusValues() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-title", "tpl-draft-reading-list", "title", "Title", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned-1", "tpl-draft-reading-list", "planned", "Planned", 1),
                        new TemplateStatusEntity("status-planned-2", "tpl-draft-reading-list", "planned", "Planned Again", 2)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("duplicate_status_value");
    }

    @Test
    void publishRejectsUnsupportedFieldType() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-title", "tpl-draft-reading-list", "title", "Title", "formula", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("unsupported_field_type");
    }

    @Test
    void publishRejectsReservedFieldKey() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-status", "tpl-draft-reading-list", "status", "Status", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("reserved_field_key");
    }

    @Test
    void publishRejectsSelectFieldWithoutOptions() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-phase", "tpl-draft-reading-list", "phase", "Phase", "select", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("missing_select_options");
    }

    @Test
    void publishAllowsSelectFieldWithOptions() {
        TemplateDefinitionEntity draft = draftDefinition("reading-list", "planned");
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("reading-list"))
                .thenReturn(Optional.of(draft));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-phase", "tpl-draft-reading-list", "phase", "Phase", "select", true, 1)
                ));
        when(templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(List.of("field-phase")))
                .thenReturn(List.of(
                        new TemplateFieldOptionEntity("option-planning", "field-phase", "planning", "Planning", 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-draft-reading-list"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-planned", "tpl-draft-reading-list", "planned", "Planned", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("reading-list");

        assertThat(response.published()).isTrue();
        assertThat(response.template().fields().getFirst().options()).hasSize(1);
    }

    @Test
    void activeTemplatesCannotBePublishedAgain() {
        TemplateDefinitionEntity active = new TemplateDefinitionEntity(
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
                LocalDateTime.parse("2026-05-12T09:00:00"),
                LocalDateTime.parse("2026-05-12T09:00:00")
        );
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(active));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-job-search-v1"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-company", "tpl-job-search-v1", "company", "Company", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-job-search-v1"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-saved", "tpl-job-search-v1", "saved", "Saved", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("job-search");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("lifecycle_transition_invalid");
    }

    @Test
    void archivedTemplatesCannotBePublishedAgain() {
        TemplateDefinitionEntity archived = new TemplateDefinitionEntity(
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
                LocalDateTime.parse("2026-05-12T09:00:00"),
                LocalDateTime.parse("2026-05-12T09:00:00")
        );
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("archived-template"))
                .thenReturn(Optional.of(archived));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-archived-v1"))
                .thenReturn(List.of(
                        new TemplateFieldEntity("field-company", "tpl-archived-v1", "company", "Company", "text", true, 1)
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-archived-v1"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-saved", "tpl-archived-v1", "saved", "Saved", 1)
                ));

        TemplatePublicationResponse response = templatePublicationService.publishDraft("archived-template");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors())
                .extracting(error -> error.code())
                .contains("lifecycle_transition_invalid");
    }

    @Test
    void missingTemplateFailsCleanly() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("missing"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> templatePublicationService.validateDraftForPublication("missing"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template not found: missing");
    }

    private TemplateDefinitionEntity draftDefinition(String templateId, String initialStatus) {
        return new TemplateDefinitionEntity(
                "tpl-draft-" + templateId,
                templateId,
                1,
                "Reading List",
                "Track books to read.",
                "reading",
                initialStatus,
                false,
                false,
                "draft",
                LocalDateTime.parse("2026-05-12T09:00:00"),
                LocalDateTime.parse("2026-05-12T09:00:00")
        );
    }
}
