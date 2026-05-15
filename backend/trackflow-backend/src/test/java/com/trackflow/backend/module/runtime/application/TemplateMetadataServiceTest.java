package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.application.impl.TemplateMetadataServiceImpl;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TemplateMetadataServiceTest {

    private static final TemplateDefinitionValidationService VALIDATION_SERVICE =
            new TemplateDefinitionValidationService();

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Mock
    private TemplateFieldRepository templateFieldRepository;

    @Mock
    private TemplateFieldOptionRepository templateFieldOptionRepository;

    @Mock
    private TemplateStatusRepository templateStatusRepository;

    private TemplateMetadataService service;

    @Test
    void returnsTheSeededJobSearchTemplate() {
        service = createService();
        stubJobSearchTemplate();

        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.templateId()).isEqualTo("job-search");
        assertThat(template.templateVersion()).isEqualTo(1);
        assertThat(template.name()).isEqualTo("Job Search");
        assertThat(template.description()).contains("Track job applications");
    }

    @Test
    void jobSearchTemplateContainsExpectedFields() {
        service = createService();
        stubJobSearchTemplate();

        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.fields())
                .extracting(TemplateFieldMetadata::key)
                .containsExactly("company", "role", "jobLink", "notes");

        assertThat(template.fields())
                .filteredOn(TemplateFieldMetadata::required)
                .extracting(TemplateFieldMetadata::key)
                .containsExactly("company", "role");
    }

    @Test
    void jobSearchTemplateContainsExpectedStatuses() {
        service = createService();
        stubJobSearchTemplate();

        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.statuses())
                .extracting(TemplateStatusMetadata::value)
                .containsExactly("saved", "applied", "interview", "offer", "rejected");
    }

    @Test
    void selectFieldTemplateReturnsConfiguredOptions() {
        service = createService();
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "travel-planner",
                "active"
        )).thenReturn(Optional.of(activeDefinition(
                "tpl-travel-planner-v1",
                "travel-planner",
                "Travel Planner",
                "Plan trips with a runtime-safe select field.",
                "trip",
                "planning",
                LocalDateTime.parse("2026-05-11T10:17:00")
        )));
        List<TemplateFieldEntity> fields = List.of(
                new TemplateFieldEntity("field-destination", "tpl-travel-planner-v1", "destination", "Destination", "text", true, 1),
                new TemplateFieldEntity("field-phase", "tpl-travel-planner-v1", "phase", "Phase", "select", true, 2)
        );
        stubDefinitionDetails("tpl-travel-planner-v1", fields, List.of(
                new TemplateStatusEntity("status-planning", "tpl-travel-planner-v1", "planning", "Planning", 1)
        ));
        when(templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(List.of("field-destination", "field-phase")))
                .thenReturn(List.of(
                        new TemplateFieldOptionEntity("option-phase-planning", "field-phase", "planning", "Planning", 1),
                        new TemplateFieldOptionEntity("option-phase-booked", "field-phase", "booked", "Booked", 2)
                ));

        TemplateMetadata template = service.getTemplate("travel-planner");

        assertThat(template.fields())
                .filteredOn(field -> field.key().equals("phase"))
                .singleElement()
                .satisfies(field -> assertThat(field.options())
                        .extracting(TemplateFieldOptionMetadata::value)
                        .containsExactly("planning", "booked"));
    }

    @Test
    void unknownTemplateReturnsNotFound() {
        service = createService();
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "unknown",
                "active"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTemplate("unknown"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template not found: unknown");
    }

    @Test
    void listActiveTemplatesReturnsOnlyPublicSafeSummaries() {
        service = createService();

        when(templateDefinitionRepository.findByLifecycleStatusAndActiveTrueOrderByNameAscTemplateVersionAsc("active"))
                .thenReturn(List.of(
                        activeDefinition(
                                "tpl-job-search-v1",
                                "job-search",
                                "Job Search",
                                "Track job applications through statuses, notes, and timeline events.",
                                "application",
                                "saved",
                                LocalDateTime.parse("2026-05-11T10:15:00")
                        ),
                        activeDefinition(
                                "tpl-project-tracker-v1",
                                "project-tracker",
                                "Project Tracker",
                                "Track projects through planning, execution, review, and completion.",
                                "project",
                                "planned",
                                LocalDateTime.parse("2026-05-11T10:16:00")
                        )
                ));
        stubDefinitionDetails("tpl-job-search-v1", jobSearchFields(), jobSearchStatuses());
        stubDefinitionDetails("tpl-project-tracker-v1", projectTrackerFields(), projectTrackerStatuses());

        assertThat(service.listActiveTemplates())
                .extracting(template -> template.templateId() + ":" + template.templateVersion() + ":" + template.name())
                .containsExactly("job-search:1:Job Search", "project-tracker:1:Project Tracker");
        verify(templateDefinitionRepository).findByLifecycleStatusAndActiveTrueOrderByNameAscTemplateVersionAsc("active");
    }

    @Test
    void getRuntimeContextUsesPersistedDefinitionValues() {
        service = createService();
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "job-search",
                "active"
        )).thenReturn(Optional.of(activeDefinition(
                "tpl-job-search-v1",
                "job-search",
                "Job Search",
                "Track job applications through statuses, notes, and timeline events.",
                "application",
                "saved",
                LocalDateTime.parse("2026-05-11T10:15:00")
        )));
        stubDefinitionDetails("tpl-job-search-v1", jobSearchFields(), jobSearchStatuses());

        TemplateRuntimeContext runtimeContext = service.getRuntimeContext("job-search");

        assertThat(runtimeContext.templateId()).isEqualTo("job-search");
        assertThat(runtimeContext.templateVersion()).isEqualTo(1);
        assertThat(runtimeContext.recordType()).isEqualTo("application");
        assertThat(runtimeContext.initialStatus()).isEqualTo("saved");
    }

    @Test
    void returnsTheSeededProjectTrackerTemplateInDisplayOrder() {
        service = createService();
        stubProjectTrackerTemplate();

        TemplateMetadata template = service.getTemplate("project-tracker");

        assertThat(template.templateId()).isEqualTo("project-tracker");
        assertThat(template.templateVersion()).isEqualTo(1);
        assertThat(template.name()).isEqualTo("Project Tracker");
        assertThat(template.fields())
                .extracting(TemplateFieldMetadata::key)
                .containsExactly("name", "owner", "dueDate", "notes");
        assertThat(template.statuses())
                .extracting(TemplateStatusMetadata::value)
                .containsExactly("planned", "in_progress", "blocked", "done");
    }

    @Test
    void invalidLifecycleActiveTemplateFailsWithControlledError() {
        service = createService();
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "job-search",
                "active"
        )).thenReturn(Optional.of(activeDefinition(
                "tpl-job-search-v1",
                "job-search",
                "Job Search",
                "Track job applications through statuses, notes, and timeline events.",
                "application",
                "missing",
                LocalDateTime.parse("2026-05-11T10:15:00")
        )));
        stubDefinitionDetails("tpl-job-search-v1", jobSearchFields(), jobSearchStatuses());

        assertThatThrownBy(() -> service.getRuntimeContext("job-search"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Persisted template metadata is invalid for template: job-search");
    }

    @Test
    void draftTemplateCannotBeResolvedAsRuntimeTemplate() {
        service = createService();
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "reading-list",
                "active"
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getRuntimeContext("reading-list"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template not found: reading-list");
    }

    private TemplateMetadataService createService() {
        return new TemplateMetadataServiceImpl(
                templateDefinitionRepository,
                templateFieldRepository,
                templateFieldOptionRepository,
                templateStatusRepository,
                VALIDATION_SERVICE
        );
    }

    private void stubJobSearchTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "job-search",
                "active"
        )).thenReturn(Optional.of(activeDefinition(
                "tpl-job-search-v1",
                "job-search",
                "Job Search",
                "Track job applications through statuses, notes, and timeline events.",
                "application",
                "saved",
                LocalDateTime.parse("2026-05-11T10:15:00")
        )));
        stubDefinitionDetails("tpl-job-search-v1", jobSearchFields(), jobSearchStatuses());
    }

    private void stubProjectTrackerTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
                "project-tracker",
                "active"
        )).thenReturn(Optional.of(activeDefinition(
                "tpl-project-tracker-v1",
                "project-tracker",
                "Project Tracker",
                "Track projects through planning, execution, review, and completion.",
                "project",
                "planned",
                LocalDateTime.parse("2026-05-11T10:16:00")
        )));
        stubDefinitionDetails("tpl-project-tracker-v1", projectTrackerFields(), projectTrackerStatuses());
    }

    private void stubDefinitionDetails(
            String templateDefinitionId,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinitionId))
                .thenReturn(fields);
        when(templateFieldOptionRepository.findByTemplateFieldIdInOrderByDisplayOrderAsc(
                fields.stream().map(TemplateFieldEntity::getId).toList()
        )).thenReturn(List.of());
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc(templateDefinitionId))
                .thenReturn(statuses);
    }

    private TemplateDefinitionEntity activeDefinition(
            String id,
            String templateId,
            String name,
            String description,
            String recordType,
            String initialStatus,
            LocalDateTime createdAt
    ) {
        return new TemplateDefinitionEntity(
                id,
                templateId,
                1,
                name,
                description,
                recordType,
                initialStatus,
                true,
                true,
                "active",
                createdAt,
                createdAt
        );
    }

    private List<TemplateFieldEntity> jobSearchFields() {
        return List.of(
                new TemplateFieldEntity("field-company", "tpl-job-search-v1", "company", "Company", "text", true, 1),
                new TemplateFieldEntity("field-role", "tpl-job-search-v1", "role", "Role", "text", true, 2),
                new TemplateFieldEntity("field-job-link", "tpl-job-search-v1", "jobLink", "Job Link", "url", false, 3),
                new TemplateFieldEntity("field-notes", "tpl-job-search-v1", "notes", "Initial Notes", "textarea", false, 4)
        );
    }

    private List<TemplateStatusEntity> jobSearchStatuses() {
        return List.of(
                new TemplateStatusEntity("status-saved", "tpl-job-search-v1", "saved", "Saved", 1),
                new TemplateStatusEntity("status-applied", "tpl-job-search-v1", "applied", "Applied", 2),
                new TemplateStatusEntity("status-interview", "tpl-job-search-v1", "interview", "Interview", 3),
                new TemplateStatusEntity("status-offer", "tpl-job-search-v1", "offer", "Offer", 4),
                new TemplateStatusEntity("status-rejected", "tpl-job-search-v1", "rejected", "Rejected", 5)
        );
    }

    private List<TemplateFieldEntity> projectTrackerFields() {
        return List.of(
                new TemplateFieldEntity("field-name", "tpl-project-tracker-v1", "name", "Project Name", "text", true, 1),
                new TemplateFieldEntity("field-owner", "tpl-project-tracker-v1", "owner", "Owner", "text", false, 2),
                new TemplateFieldEntity("field-due-date", "tpl-project-tracker-v1", "dueDate", "Due Date", "date", false, 3),
                new TemplateFieldEntity("field-notes", "tpl-project-tracker-v1", "notes", "Notes", "textarea", false, 4)
        );
    }

    private List<TemplateStatusEntity> projectTrackerStatuses() {
        return List.of(
                new TemplateStatusEntity("status-planned", "tpl-project-tracker-v1", "planned", "Planned", 1),
                new TemplateStatusEntity("status-in-progress", "tpl-project-tracker-v1", "in_progress", "In Progress", 2),
                new TemplateStatusEntity("status-blocked", "tpl-project-tracker-v1", "blocked", "Blocked", 3),
                new TemplateStatusEntity("status-done", "tpl-project-tracker-v1", "done", "Done", 4)
        );
    }
}
