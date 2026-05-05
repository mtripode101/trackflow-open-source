package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DefaultTemplateContextResolverTest {

    @Test
    void resolvesTheNormalizedJobSearchTemplateContext() {
        DefaultTemplateContextResolver resolver = new DefaultTemplateContextResolver();

        TemplateRuntimeContext context = resolver.resolveRuntimeContext("ws-001", "mod-001", "application");

        assertThat(context.templateId()).isEqualTo("job-search");
        assertThat(context.templateVersion()).isEqualTo(1);
        assertThat(context.recordType()).isEqualTo("application");
        assertThat(context.initialStatus()).isEqualTo("saved");
    }
}
