package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DefaultTemplateContextResolverTest {

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Test
    void resolvesTheNormalizedJobSearchTemplateContext() {
        when(templateDefinitionRepository.findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(new TemplateDefinitionEntity(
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
                )));
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver(templateDefinitionRepository);

        TemplateRuntimeContext context = resolver.resolveRuntimeContext("ws-001", "mod-001", "application");

        assertThat(context.templateId()).isEqualTo("job-search");
        assertThat(context.templateVersion()).isEqualTo(1);
        assertThat(context.recordType()).isEqualTo("application");
        assertThat(context.initialStatus()).isEqualTo("saved");
    }

    @Test
    void missingPersistedTemplateMetadataFailsWithControlledError() {
        when(templateDefinitionRepository.findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.empty());
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver(templateDefinitionRepository);

        assertThatThrownBy(() -> resolver.resolveRuntimeContext("ws-001", "mod-001", "application"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Runtime template metadata is missing for template: job-search");
    }
}
