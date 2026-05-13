package com.trackflow.bff.template.api;

import com.trackflow.bff.template.application.TemplateAdminBffService;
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
@RequestMapping("/api/v1/template-admin/templates")
@Tag(name = "Template Admin")
public class TemplateAdminController {

    private final TemplateAdminBffService templateAdminBffService;

    public TemplateAdminController(TemplateAdminBffService templateAdminBffService) {
        this.templateAdminBffService = templateAdminBffService;
    }

    @PostMapping("/drafts")
    @Operation(summary = "Create a draft template")
    public TemplateDraftResponse createDraft(@RequestBody CreateTemplateDraftRequest request) {
        return templateAdminBffService.createDraft(request);
    }

    @GetMapping("/{templateId}/draft")
    @Operation(summary = "Get one draft template")
    public TemplateDraftResponse getDraft(@PathVariable String templateId) {
        return templateAdminBffService.getDraft(templateId);
    }

    @PutMapping("/{templateId}/draft")
    @Operation(summary = "Update one draft template")
    public TemplateDraftResponse updateDraft(@PathVariable String templateId, @RequestBody CreateTemplateDraftRequest request) {
        return templateAdminBffService.updateDraft(templateId, request);
    }

    @PostMapping("/{templateId}/validate")
    @Operation(summary = "Validate one draft template")
    public TemplateValidationResultResponse validateDraft(@PathVariable String templateId) {
        return templateAdminBffService.validateDraft(templateId);
    }

    @PostMapping("/{templateId}/publish")
    @Operation(summary = "Publish one draft template")
    public ResponseEntity<TemplatePublicationResponse> publishDraft(@PathVariable String templateId) {
        TemplatePublicationResponse response = templateAdminBffService.publishDraft(templateId);

        if (!response.published()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        return ResponseEntity.ok(response);
    }
}
