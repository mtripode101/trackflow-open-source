package com.trackflow.bff.template.application;

import com.trackflow.bff.template.api.TemplateSummaryResponse;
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
                        template.description()
                ))
                .toList();
    }
}
