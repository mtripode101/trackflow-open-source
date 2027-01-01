package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.CreateTemplateDraftRequest;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplatePublicationResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationResultResponse;
import com.trackflow.backend.module.runtime.application.TemplateDraftService;
import com.trackflow.backend.module.runtime.application.TemplatePublicationService;
import org.springframework.stereotype.Service;

@Service
public class DefaultTemplateAdminFacade implements TemplateAdminFacade {

    private final TemplateDraftService templateDraftService;
    private final TemplatePublicationService templatePublicationService;

    public DefaultTemplateAdminFacade(
            TemplateDraftService templateDraftService,
            TemplatePublicationService templatePublicationService
    ) {
        this.templateDraftService = templateDraftService;
        this.templatePublicationService = templatePublicationService;
    }

    @Override
    public TemplateDraftResponse createDraft(CreateTemplateDraftRequest request) {
        return templateDraftService.createDraft(request);
    }

    @Override
    public TemplateDraftResponse getDraft(String templateId) {
        return templateDraftService.getDraft(templateId);
    }

    @Override
    public TemplateDraftResponse updateDraft(
            String templateId,
            CreateTemplateDraftRequest request
    ) {
        return templateDraftService.updateDraft(templateId, request);
    }

    @Override
    public TemplateValidationResultResponse validateDraft(String templateId) {
        return templatePublicationService.validateDraftForPublication(templateId);
    }

    @Override
    public TemplatePublicationResponse publishDraft(String templateId) {
        return templatePublicationService.publishDraft(templateId);
    }
}
