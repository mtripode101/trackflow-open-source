package com.trackflow.backend.module.runtime.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultTemplateMetadataFacadeTest {

    @Mock
    private TemplateMetadataService templateMetadataService;

    @InjectMocks
    private DefaultTemplateMetadataFacade facade;

    @Test
    void listTemplatesDelegatesToMetadataService() {
        List<TemplateSummary> expected = List.of(
                new TemplateSummary(
                        "job-search",
                        1,
                        "Job Search",
                        "Track job applications."
                )
        );

        when(templateMetadataService.listActiveTemplates()).thenReturn(expected);

        List<TemplateSummary> result = facade.listTemplates();

        assertThat(result).isSameAs(expected);
        verify(templateMetadataService).listActiveTemplates();
    }

    @Test
    void getTemplateDelegatesToMetadataService() {
        String templateId = "job-search";

        TemplateMetadata expected = new TemplateMetadata(
                templateId,
                1,
                "Job Search",
                "Track job applications.",
                List.of(),
                List.of()
        );

        when(templateMetadataService.getTemplate(templateId)).thenReturn(expected);

        TemplateMetadata result = facade.getTemplate(templateId);

        assertThat(result).isSameAs(expected);
        verify(templateMetadataService).getTemplate(templateId);
    }
}
