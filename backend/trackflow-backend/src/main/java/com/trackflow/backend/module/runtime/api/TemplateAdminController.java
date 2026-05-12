package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.TemplateDraftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal/template-admin/templates")
@Tag(name = "Template Admin")
public class TemplateAdminController {

    private final TemplateDraftService templateDraftService;

    public TemplateAdminController(TemplateDraftService templateDraftService) {
        this.templateDraftService = templateDraftService;
    }

    @PostMapping("/drafts")
    @Operation(summary = "Create a draft template")
    public TemplateDraftResponse createDraft(@RequestBody CreateTemplateDraftRequest request) {
        return templateDraftService.createDraft(request);
    }

    @GetMapping("/{templateId}/draft")
    @Operation(summary = "Get the current draft template by public template ID")
    public TemplateDraftResponse getDraft(@PathVariable String templateId) {
        return templateDraftService.getDraft(templateId);
    }
}
