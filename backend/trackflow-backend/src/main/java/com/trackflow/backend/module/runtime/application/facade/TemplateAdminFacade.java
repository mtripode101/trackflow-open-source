package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.CreateTemplateDraftRequest;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplatePublicationResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationResultResponse;

/**
 * Application boundary for template draft administration and publication.
 */
public interface TemplateAdminFacade {

    TemplateDraftResponse createDraft(CreateTemplateDraftRequest request);

    TemplateDraftResponse getDraft(String templateId);

    TemplateDraftResponse updateDraft(
            String templateId,
            CreateTemplateDraftRequest request
    );

    TemplateValidationResultResponse validateDraft(String templateId);

    TemplatePublicationResponse publishDraft(String templateId);
}
