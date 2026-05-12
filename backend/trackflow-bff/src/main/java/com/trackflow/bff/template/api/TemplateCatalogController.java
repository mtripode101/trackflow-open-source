package com.trackflow.bff.template.api;

import com.trackflow.bff.template.application.TemplateCatalogBffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the active template catalog to authenticated frontend clients.
 */
@RestController
@RequestMapping("/api/v1/templates")
@Tag(name = "Templates")
public class TemplateCatalogController {

    private final TemplateCatalogBffService templateCatalogBffService;

    public TemplateCatalogController(TemplateCatalogBffService templateCatalogBffService) {
        this.templateCatalogBffService = templateCatalogBffService;
    }

    @GetMapping
    @Operation(summary = "List active templates")
    public List<TemplateSummaryResponse> listTemplates() {
        return templateCatalogBffService.listTemplates();
    }

    @GetMapping("/{templateId}")
    @Operation(summary = "Get one active template detail")
    public TemplateDetailResponse getTemplate(@PathVariable String templateId) {
        return templateCatalogBffService.getTemplate(templateId);
    }
}
