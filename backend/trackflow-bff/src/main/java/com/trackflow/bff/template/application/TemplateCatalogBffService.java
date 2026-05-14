package com.trackflow.bff.template.application;

import com.trackflow.bff.template.api.TemplateSummaryResponse;
import com.trackflow.bff.template.api.TemplateDetailResponse;
import com.trackflow.bff.template.api.TemplateFieldResponse;
import com.trackflow.bff.template.api.TemplateStatusResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Exposes the active persisted template catalog to the frontend.
 */
@Service
public class TemplateCatalogBffService {

    private final RestClient restClient;

    public TemplateCatalogBffService(
            RestClient.Builder restClientBuilder,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.restClient = restClientBuilder
                .baseUrl(backendBaseUrl)
                .build();
    }

    public List<TemplateSummaryResponse> listTemplates() {
        List<BackendTemplateSummaryResponse> backendTemplates = restClient.get()
                .uri("/api/v1/internal/templates")
                .retrieve()
                .body(new ParameterizedTypeReference<List<BackendTemplateSummaryResponse>>() {
                });

        if (backendTemplates == null) {
            return List.of();
        }

        return backendTemplates.stream()
                .map(template -> new TemplateSummaryResponse(
                        template.templateId(),
                        template.templateVersion(),
                        template.name(),
                        template.description(),
                        "active"
                ))
                .toList();
    }

    public TemplateDetailResponse getTemplate(String templateId) {
        BackendTemplateDetailResponse backendTemplate = restClient.get()
                .uri("/api/v1/internal/templates/{templateId}", templateId)
                .retrieve()
                .body(BackendTemplateDetailResponse.class);

        if (backendTemplate == null) {
            throw new IllegalStateException("Backend returned no template detail for: " + templateId);
        }

        return new TemplateDetailResponse(
                backendTemplate.templateId(),
                backendTemplate.name(),
                backendTemplate.description(),
                "active",
                backendTemplate.fields().stream()
                        .map(field -> new TemplateFieldResponse(
                                field.key(),
                                field.label(),
                                field.type(),
                                field.required(),
                                field.options() == null
                                        ? List.of()
                                        : field.options().stream()
                                                .map(option -> new com.trackflow.bff.template.api.TemplateFieldOptionResponse(
                                                        option.value(),
                                                        option.label()
                                                ))
                                                .toList()
                        ))
                        .toList(),
                backendTemplate.statuses().stream()
                        .map(status -> new TemplateStatusResponse(status.value(), status.label()))
                        .toList()
        );
    }
}
