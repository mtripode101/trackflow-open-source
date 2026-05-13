package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DefaultTemplateContextResolverTest {

    @Mock
    private TemplateMetadataService templateMetadataService;

    @Test
    void resolvesTheNormalizedJobSearchTemplateContext() {
        when(templateMetadataService.getRuntimeContext("job-search"))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "application", "saved"));
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver(templateMetadataService);

        TemplateRuntimeContext context = resolver.resolveRuntimeContext("ws-001", "mod-001", "application");

        assertThat(context.templateId()).isEqualTo("job-search");
        assertThat(context.templateVersion()).isEqualTo(1);
        assertThat(context.recordType()).isEqualTo("application");
        assertThat(context.initialStatus()).isEqualTo("saved");
    }

    @Test
    void missingPersistedTemplateMetadataFailsWithControlledError() {
        when(templateMetadataService.getRuntimeContext("job-search"))
                .thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Template not found: job-search"));
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver(templateMetadataService);

        assertThatThrownBy(() -> resolver.resolveRuntimeContext("ws-001", "mod-001", "application"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Runtime template metadata is missing for template: job-search");
    }

    @Test
    void explicitTemplateResolutionUsesPersistedMetadata() {
        when(templateMetadataService.getRuntimeContext("job-search"))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "application", "saved"));
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver(templateMetadataService);

        TemplateRuntimeContext context = resolver.resolveRuntimeContext("ws-001", "mod-001", "application", "job-search");

        assertThat(context.templateId()).isEqualTo("job-search");
        assertThat(context.templateVersion()).isEqualTo(1);
    }

    @Test
    void explicitTemplateResolutionRejectsMismatchedRecordTypes() {
        when(templateMetadataService.getRuntimeContext("job-search"))
                .thenReturn(new TemplateRuntimeContext("job-search", 1, "task", "queued"));
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver(templateMetadataService);

        assertThatThrownBy(() -> resolver.resolveRuntimeContext("ws-001", "mod-001", "application", "job-search"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Resolved template record type does not match the requested runtime record type.");
    }
}
