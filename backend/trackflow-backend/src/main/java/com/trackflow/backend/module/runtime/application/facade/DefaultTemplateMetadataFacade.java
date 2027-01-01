package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Default application facade for runtime template metadata queries.
 */
@Service
public class DefaultTemplateMetadataFacade implements TemplateMetadataFacade {

    private final TemplateMetadataService templateMetadataService;

    public DefaultTemplateMetadataFacade(
            TemplateMetadataService templateMetadataService
    ) {
        this.templateMetadataService = templateMetadataService;
    }

    @Override
    public List<TemplateSummary> listTemplates() {
        return templateMetadataService.listActiveTemplates();
    }

    @Override
    public TemplateMetadata getTemplate(String templateId) {
        return templateMetadataService.getTemplate(templateId);
    }
}
