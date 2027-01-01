package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import java.util.List;

/**
 * Application boundary for runtime template metadata queries.
 */
public interface TemplateMetadataFacade {

    List<TemplateSummary> listTemplates();

    TemplateMetadata getTemplate(String templateId);
}
