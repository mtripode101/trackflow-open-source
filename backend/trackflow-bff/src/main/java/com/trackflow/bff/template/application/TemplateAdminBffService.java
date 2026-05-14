package com.trackflow.bff.template.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trackflow.bff.template.api.CreateTemplateDraftFieldRequest;
import com.trackflow.bff.template.api.CreateTemplateDraftFieldOptionRequest;
import com.trackflow.bff.template.api.CreateTemplateDraftRequest;
import com.trackflow.bff.template.api.CreateTemplateDraftStatusRequest;
import com.trackflow.bff.template.api.TemplateDraftFieldResponse;
import com.trackflow.bff.template.api.TemplateDraftFieldOptionResponse;
import com.trackflow.bff.template.api.TemplateDraftResponse;
import com.trackflow.bff.template.api.TemplateDraftStatusResponse;
import com.trackflow.bff.template.api.TemplatePublicationResponse;
import com.trackflow.bff.template.api.TemplateValidationErrorResponse;
import com.trackflow.bff.template.api.TemplateValidationResultResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TemplateAdminBffService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public TemplateAdminBffService(
            RestClient.Builder restClientBuilder,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClientBuilder.baseUrl(backendBaseUrl).build();
        this.objectMapper = objectMapper;
    }

    public TemplateDraftResponse createDraft(CreateTemplateDraftRequest request) {
        BackendTemplateDraftResponse backendResponse = restClient.post()
                .uri("/api/v1/internal/template-admin/templates/drafts")
                .body(toBackendRequest(request))
                .retrieve()
                .body(BackendTemplateDraftResponse.class);

        return requireDraftResponse(backendResponse, request.templateId());
    }

    public TemplateDraftResponse getDraft(String templateId) {
        BackendTemplateDraftResponse backendResponse = restClient.get()
                .uri("/api/v1/internal/template-admin/templates/{templateId}/draft", templateId)
                .retrieve()
                .body(BackendTemplateDraftResponse.class);

        return requireDraftResponse(backendResponse, templateId);
    }

    public TemplateDraftResponse updateDraft(String templateId, CreateTemplateDraftRequest request) {
        BackendTemplateDraftResponse backendResponse = restClient.put()
                .uri("/api/v1/internal/template-admin/templates/{templateId}/draft", templateId)
                .body(toBackendRequest(request))
                .retrieve()
                .body(BackendTemplateDraftResponse.class);

        return requireDraftResponse(backendResponse, templateId);
    }

    public TemplateValidationResultResponse validateDraft(String templateId) {
        BackendTemplateValidationResultResponse backendResponse = restClient.post()
                .uri("/api/v1/internal/template-admin/templates/{templateId}/validate", templateId)
                .retrieve()
                .body(BackendTemplateValidationResultResponse.class);

        if (backendResponse == null) {
            throw new IllegalStateException("Backend returned no validation response for template: " + templateId);
        }

        return toValidationResponse(backendResponse);
    }

    public TemplatePublicationResponse publishDraft(String templateId) {
        try {
            BackendTemplatePublicationResponse backendResponse = restClient.post()
                    .uri("/api/v1/internal/template-admin/templates/{templateId}/publish", templateId)
                    .retrieve()
                    .body(BackendTemplatePublicationResponse.class);

            return requirePublicationResponse(backendResponse, templateId);
        } catch (HttpClientErrorException.BadRequest exception) {
            return parsePublicationError(exception, templateId);
        }
    }

    private TemplatePublicationResponse parsePublicationError(HttpClientErrorException.BadRequest exception, String templateId) {
        try {
            BackendTemplatePublicationResponse backendResponse =
                    objectMapper.readValue(exception.getResponseBodyAsString(), BackendTemplatePublicationResponse.class);
            return requirePublicationResponse(backendResponse, templateId);
        } catch (JsonProcessingException jsonProcessingException) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Backend returned an unreadable publish response for template: " + templateId,
                    jsonProcessingException
            );
        }
    }

    private BackendCreateTemplateDraftRequest toBackendRequest(CreateTemplateDraftRequest request) {
        return new BackendCreateTemplateDraftRequest(
                request.templateId(),
                request.name(),
                request.description(),
                request.recordType(),
                request.initialStatus(),
                request.fields() == null
                        ? List.of()
                        : request.fields().stream()
                                .map(this::toBackendFieldRequest)
                                .toList(),
                request.statuses() == null
                        ? List.of()
                        : request.statuses().stream()
                                .map(this::toBackendStatusRequest)
                                .toList()
        );
    }

    private BackendCreateTemplateDraftFieldRequest toBackendFieldRequest(CreateTemplateDraftFieldRequest field) {
        return new BackendCreateTemplateDraftFieldRequest(
                field.fieldKey(),
                field.label(),
                field.fieldType(),
                field.required(),
                field.displayOrder(),
                field.options() == null
                        ? List.of()
                        : field.options().stream()
                                .map(this::toBackendFieldOptionRequest)
                                .toList()
        );
    }

    private BackendCreateTemplateDraftFieldOptionRequest toBackendFieldOptionRequest(CreateTemplateDraftFieldOptionRequest option) {
        return new BackendCreateTemplateDraftFieldOptionRequest(
                option.value(),
                option.label(),
                option.displayOrder()
        );
    }

    private BackendCreateTemplateDraftStatusRequest toBackendStatusRequest(CreateTemplateDraftStatusRequest status) {
        return new BackendCreateTemplateDraftStatusRequest(
                status.statusValue(),
                status.label(),
                status.displayOrder()
        );
    }

    private TemplateDraftResponse requireDraftResponse(BackendTemplateDraftResponse backendResponse, String templateId) {
        if (backendResponse == null) {
            throw new IllegalStateException("Backend returned no draft response for template: " + templateId);
        }

        return toDraftResponse(backendResponse);
    }

    private TemplatePublicationResponse requirePublicationResponse(
            BackendTemplatePublicationResponse backendResponse,
            String templateId
    ) {
        if (backendResponse == null) {
            throw new IllegalStateException("Backend returned no publish response for template: " + templateId);
        }

        return new TemplatePublicationResponse(
                backendResponse.published(),
                toValidationResponse(backendResponse.validation()),
                backendResponse.template() == null ? null : toDraftResponse(backendResponse.template())
        );
    }

    private TemplateDraftResponse toDraftResponse(BackendTemplateDraftResponse backendResponse) {
        return new TemplateDraftResponse(
                backendResponse.templateId(),
                backendResponse.templateVersion(),
                backendResponse.lifecycleStatus(),
                backendResponse.name(),
                backendResponse.description(),
                backendResponse.recordType(),
                backendResponse.initialStatus(),
                backendResponse.fields().stream()
                        .map(field -> new TemplateDraftFieldResponse(
                                field.fieldKey(),
                                field.label(),
                                field.fieldType(),
                                field.required(),
                                field.displayOrder(),
                                field.options() == null
                                        ? List.of()
                                        : field.options().stream()
                                                .map(option -> new TemplateDraftFieldOptionResponse(
                                                        option.value(),
                                                        option.label(),
                                                        option.displayOrder()
                                                ))
                                                .toList()
                        ))
                        .toList(),
                backendResponse.statuses().stream()
                        .map(status -> new TemplateDraftStatusResponse(
                                status.statusValue(),
                                status.label(),
                                status.displayOrder()
                        ))
                        .toList()
        );
    }

    private TemplateValidationResultResponse toValidationResponse(BackendTemplateValidationResultResponse backendResponse) {
        return new TemplateValidationResultResponse(
                backendResponse.valid(),
                backendResponse.errors().stream()
                        .map(error -> new TemplateValidationErrorResponse(
                                error.code(),
                                error.field(),
                                error.message()
                        ))
                        .toList()
        );
    }
}
