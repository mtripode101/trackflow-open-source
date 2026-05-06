package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.trackflow.backend.module.runtime.application.impl.TemplateMetadataServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class TemplateMetadataServiceTest {

    private final TemplateMetadataService service = new TemplateMetadataServiceImpl();

    @Test
    void returnsTheSeededJobSearchTemplate() {
        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.templateId()).isEqualTo("job-search");
        assertThat(template.templateVersion()).isEqualTo(1);
        assertThat(template.name()).isEqualTo("Job Search");
        assertThat(template.description()).contains("Track job applications");
    }

    @Test
    void jobSearchTemplateContainsExpectedFields() {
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
        TemplateMetadata template = service.getTemplate("job-search");

        assertThat(template.statuses())
                .extracting(TemplateStatusMetadata::value)
                .containsExactly("saved", "applied", "interview", "offer", "rejected");
    }

    @Test
    void unknownTemplateReturnsNotFound() {
        assertThatThrownBy(() -> service.getTemplate("unknown"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template not found: unknown");
    }
}
