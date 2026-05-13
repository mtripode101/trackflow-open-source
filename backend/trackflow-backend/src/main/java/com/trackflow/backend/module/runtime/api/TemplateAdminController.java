package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.TemplateDraftService;
import com.trackflow.backend.module.runtime.application.TemplatePublicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal/template-admin/templates")
@Tag(name = "Template Admin")
public class TemplateAdminController {

    private final TemplateDraftService templateDraftService;
    private final TemplatePublicationService templatePublicationService;

    public TemplateAdminController(
            TemplateDraftService templateDraftService,
            TemplatePublicationService templatePublicationService
    ) {
        this.templateDraftService = templateDraftService;
        this.templatePublicationService = templatePublicationService;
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

    @PutMapping("/{templateId}/draft")
    @Operation(summary = "Update the current draft template by public template ID")
    public TemplateDraftResponse updateDraft(@PathVariable String templateId, @RequestBody CreateTemplateDraftRequest request) {
        return templateDraftService.updateDraft(templateId, request);
    }

    @PostMapping("/{templateId}/validate")
    @Operation(summary = "Validate a draft template for publication")
    public TemplateValidationResultResponse validateDraft(@PathVariable String templateId) {
        return templatePublicationService.validateDraftForPublication(templateId);
    }

    @PostMapping("/{templateId}/publish")
    @Operation(summary = "Publish a draft template")
    public ResponseEntity<TemplatePublicationResponse> publishDraft(@PathVariable String templateId) {
        TemplatePublicationResponse response = templatePublicationService.publishDraft(templateId);

        if (!response.published()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        return ResponseEntity.ok(response);
    }
}
