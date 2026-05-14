package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes template metadata through the internal runtime API.
 */
@RestController
@RequestMapping("/api/v1/internal/templates")
@Tag(name = "Runtime Templates")
public class TemplateMetadataController {

    private final TemplateMetadataService templateMetadataService;

    public TemplateMetadataController(TemplateMetadataService templateMetadataService) {
        this.templateMetadataService = templateMetadataService;
    }

    @GetMapping
    @Operation(summary = "List active runtime templates")
    public List<TemplateSummaryResponse> listTemplates() {
        List<TemplateSummary> templates = templateMetadataService.listActiveTemplates();

        return templates.stream()
                .map(template -> new TemplateSummaryResponse(
                        template.templateId(),
                        template.templateVersion(),
                        template.name(),
                        template.description()
                ))
                .toList();
    }

    @GetMapping("/{templateId}")
    @Operation(summary = "Get metadata for one seeded runtime template")
    public TemplateResponse getTemplate(@PathVariable String templateId) {
        TemplateMetadata template = templateMetadataService.getTemplate(templateId);

        return new TemplateResponse(
                template.templateId(),
                template.name(),
                template.description(),
                template.fields().stream()
                        .map(field -> new TemplateFieldResponse(
                                field.key(),
                                field.label(),
                                field.type(),
                                field.required(),
                                field.options().stream()
                                        .map(option -> new TemplateFieldOptionResponse(option.value(), option.label()))
                                        .toList()
                        ))
                        .toList(),
                template.statuses().stream()
                        .map(status -> new TemplateStatusResponse(status.value(), status.label()))
                        .toList()
        );
    }
}
