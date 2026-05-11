package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.application.impl.TemplateMetadataServiceImpl;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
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

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Mock
    private TemplateFieldRepository templateFieldRepository;

    @Mock
    private TemplateStatusRepository templateStatusRepository;

    private TemplateMetadataService service;

    @Test
    void returnsTheSeededJobSearchTemplate() {
        service = new TemplateMetadataServiceImpl(
                templateDefinitionRepository,
                templateFieldRepository,
                templateStatusRepository
        );
        stubJobSearchTemplate();

        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.templateId()).isEqualTo("job-search");
        assertThat(template.templateVersion()).isEqualTo(1);
        assertThat(template.name()).isEqualTo("Job Search");
        assertThat(template.description()).contains("Track job applications");
    }

    @Test
    void jobSearchTemplateContainsExpectedFields() {
        service = new TemplateMetadataServiceImpl(
                templateDefinitionRepository,
                templateFieldRepository,
                templateStatusRepository
        );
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
        service = new TemplateMetadataServiceImpl(
                templateDefinitionRepository,
                templateFieldRepository,
                templateStatusRepository
        );
        stubJobSearchTemplate();

        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.statuses())
                .extracting(TemplateStatusMetadata::value)
                .containsExactly("saved", "applied", "interview", "offer", "rejected");
    }

    @Test
    void unknownTemplateReturnsNotFound() {
        service = new TemplateMetadataServiceImpl(
                templateDefinitionRepository,
                templateFieldRepository,
                templateStatusRepository
        );
        when(templateDefinitionRepository.findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc("unknown"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTemplate("unknown"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template not found: unknown");
    }

    private void stubJobSearchTemplate() {
        TemplateDefinitionEntity definition = new TemplateDefinitionEntity(
                "tpl-job-search-v1",
                "job-search",
                1,
                "Job Search",
                "Track job applications through statuses, notes, and timeline events.",
                "application",
                "saved",
                true,
                true,
                LocalDateTime.parse("2026-05-11T10:15:00"),
                LocalDateTime.parse("2026-05-11T10:15:00")
        );

        when(templateDefinitionRepository.findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(definition));
        when(templateFieldRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-job-search-v1"))
                .thenReturn(List.of(
                        new TemplateFieldEntity(
                                "field-company",
                                "tpl-job-search-v1",
                                "company",
                                "Company",
                                "text",
                                true,
                                1
                        ),
                        new TemplateFieldEntity(
                                "field-role",
                                "tpl-job-search-v1",
                                "role",
                                "Role",
                                "text",
                                true,
                                2
                        ),
                        new TemplateFieldEntity(
                                "field-job-link",
                                "tpl-job-search-v1",
                                "jobLink",
                                "Job Link",
                                "url",
                                false,
                                3
                        ),
                        new TemplateFieldEntity(
                                "field-notes",
                                "tpl-job-search-v1",
                                "notes",
                                "Initial Notes",
                                "textarea",
                                false,
                                4
                        )
                ));
        when(templateStatusRepository.findByTemplateDefinitionIdOrderByDisplayOrderAsc("tpl-job-search-v1"))
                .thenReturn(List.of(
                        new TemplateStatusEntity("status-saved", "tpl-job-search-v1", "saved", "Saved", 1),
                        new TemplateStatusEntity("status-applied", "tpl-job-search-v1", "applied", "Applied", 2),
                        new TemplateStatusEntity("status-interview", "tpl-job-search-v1", "interview", "Interview", 3),
                        new TemplateStatusEntity("status-offer", "tpl-job-search-v1", "offer", "Offer", 4),
                        new TemplateStatusEntity("status-rejected", "tpl-job-search-v1", "rejected", "Rejected", 5)
                ));
    }
}
