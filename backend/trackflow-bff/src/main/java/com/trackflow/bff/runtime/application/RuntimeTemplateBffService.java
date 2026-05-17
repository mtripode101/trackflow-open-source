package com.trackflow.bff.runtime.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trackflow.bff.api.ApiFieldErrorResponse;
import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.ChangeRuntimeRecordStatusRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeNoteRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineItemResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineResponse;
import com.trackflow.bff.runtime.api.UpdateRuntimeRecordRequest;
import com.trackflow.bff.jobsearch.application.AuthenticatedRuntimeContext;
import com.trackflow.bff.jobsearch.application.AuthenticatedRuntimeContextResolver;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Thin BFF proxy for generic runtime record creation.
 * Lifecycle and field validation stay in the backend; this service only maps
 * frontend-safe DTOs and normalizes backend error categories.
 */
@Service
public class RuntimeTemplateBffService {

    private final RestClient restClient;
    private final AuthenticatedRuntimeContextResolver runtimeContextResolver;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RuntimeTemplateBffService(
            RestClient.Builder restClientBuilder,
            AuthenticatedRuntimeContextResolver runtimeContextResolver,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.runtimeContextResolver = runtimeContextResolver;
        this.restClient = restClientBuilder
                .baseUrl(backendBaseUrl)
                .build();
    }

    public RuntimeRecordListResponse listRecords(String templateId) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeRecordListResponse> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/internal/runtime/templates/{templateId}/records")
                            .queryParam("workspaceId", runtimeContext.workspaceId())
                            .queryParam("moduleInstanceId", runtimeContext.moduleInstanceId())
                            .build(templateId))
                    .retrieve()
                    .toEntity(BackendRuntimeRecordListResponse.class);

            BackendRuntimeRecordListResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime record list response.");
            }

            List<RuntimeRecordResponse> records = body.records() == null
                    ? List.of()
                    : body.records().stream().map(this::toRuntimeRecordResponse).toList();

            return new RuntimeRecordListResponse(records);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "template_not_found", "Template not found.");
        }
    }

    public RuntimeRecordResponse getRecord(String templateId, String publicId) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeRecordDetailResponse> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/internal/runtime/templates/{templateId}/records/{publicId}")
                            .queryParam("workspaceId", runtimeContext.workspaceId())
                            .queryParam("moduleInstanceId", runtimeContext.moduleInstanceId())
                            .build(templateId, publicId))
                    .retrieve()
                    .toEntity(BackendRuntimeRecordDetailResponse.class);

            BackendRuntimeRecordDetailResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime record detail response.");
            }

            return toRuntimeRecordResponse(body);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "runtime_record_not_found", "Runtime record not found.");
        }
    }

    public RuntimeRecordResponse createRecord(String templateId, CreateRuntimeRecordRequest request) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeRecordResponse> response = restClient.post()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records", templateId)
                    .body(new BackendCreateRuntimeRecordRequest(
                            runtimeContext.workspaceId(),
                            runtimeContext.moduleInstanceId(),
                            runtimeContext.actorId(),
                            request.fieldValues()
                    ))
                    .retrieve()
                    .toEntity(BackendRuntimeRecordResponse.class);

            BackendRuntimeRecordResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime record response.");
            }

            return toRuntimeRecordResponse(body);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "template_not_found", "Template not found.");
        }
    }

    public RuntimeRecordResponse changeStatus(
            String templateId,
            String publicId,
            ChangeRuntimeRecordStatusRequest request
    ) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeRecordDetailResponse> response = restClient.post()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records/{publicId}/status", templateId, publicId)
                    .body(new BackendChangeRuntimeRecordStatusRequest(
                            runtimeContext.workspaceId(),
                            runtimeContext.moduleInstanceId(),
                            runtimeContext.actorId(),
                            request == null ? null : request.status()
                    ))
                    .retrieve()
                    .toEntity(BackendRuntimeRecordDetailResponse.class);

            BackendRuntimeRecordDetailResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime status response.");
            }

            return toRuntimeRecordResponse(body);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "runtime_record_not_found", "Runtime record not found.");
        }
    }

    public RuntimeRecordResponse updateRecord(
            String templateId,
            String publicId,
            UpdateRuntimeRecordRequest request
    ) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeRecordDetailResponse> response = restClient.put()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records/{publicId}", templateId, publicId)
                    .body(new BackendUpdateRuntimeRecordRequest(
                            runtimeContext.workspaceId(),
                            runtimeContext.moduleInstanceId(),
                            runtimeContext.actorId(),
                            request == null ? null : request.fieldValues()
                    ))
                    .retrieve()
                    .toEntity(BackendRuntimeRecordDetailResponse.class);

            BackendRuntimeRecordDetailResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime update response.");
            }

            return toRuntimeRecordResponse(body);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "runtime_record_not_found", "Runtime record not found.");
        }
    }

    public RuntimeTimelineResponse getTimeline(String templateId, String publicId) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeTimelineResponse> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/internal/runtime/templates/{templateId}/records/{publicId}/timeline")
                            .queryParam("workspaceId", runtimeContext.workspaceId())
                            .queryParam("moduleInstanceId", runtimeContext.moduleInstanceId())
                            .build(templateId, publicId))
                    .retrieve()
                    .toEntity(BackendRuntimeTimelineResponse.class);

            BackendRuntimeTimelineResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime timeline response.");
            }

            List<RuntimeTimelineItemResponse> items = body.items() == null
                    ? List.of()
                    : body.items().stream().map(this::toTimelineItemResponse).toList();
            return new RuntimeTimelineResponse(items);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "runtime_record_not_found", "Runtime record not found.");
        }
    }

    public RuntimeTimelineItemResponse addNote(
            String templateId,
            String publicId,
            CreateRuntimeNoteRequest request
    ) {
        try {
            AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve(templateId);
            ResponseEntity<BackendRuntimeTimelineItemResponse> response = restClient.post()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records/{publicId}/notes", templateId, publicId)
                    .body(new BackendCreateRuntimeNoteRequest(
                            runtimeContext.workspaceId(),
                            runtimeContext.moduleInstanceId(),
                            runtimeContext.actorId(),
                            request == null ? null : request.note()
                    ))
                    .retrieve()
                    .toEntity(BackendRuntimeTimelineItemResponse.class);

            BackendRuntimeTimelineItemResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime note response.");
            }

            return toTimelineItemResponse(body);
        } catch (HttpClientErrorException exception) {
            throw mapRuntimeError(exception, "runtime_record_not_found", "Runtime record not found.");
        }
    }

    private RuntimeApiException mapRuntimeError(
            HttpClientErrorException exception,
            String defaultNotFoundCode,
            String defaultNotFoundMessage
    ) {
        BackendRuntimeErrorResponse backendError = readBackendRuntimeError(exception);
        if (backendError != null && backendError.code() != null && !backendError.code().isBlank()) {
            return new RuntimeApiException(
                    HttpStatus.valueOf(exception.getStatusCode().value()),
                    backendError.code(),
                    backendError.message() == null || backendError.message().isBlank()
                            ? fallbackMessage(exception, defaultNotFoundMessage)
                            : backendError.message(),
                    mapFieldErrors(backendError)
            );
        }

        if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            return new RuntimeApiException(HttpStatus.NOT_FOUND, defaultNotFoundCode, defaultNotFoundMessage);
        }

        if (exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
            return new RuntimeApiException(
                    HttpStatus.BAD_REQUEST,
                    "validation_error",
                    "Runtime record request failed validation."
            );
        }

        if (exception.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
            return new RuntimeApiException(
                    HttpStatus.CONFLICT,
                    "template_not_runtime_usable",
                    "Template is not runtime-usable in its current lifecycle state."
            );
        }

        return new RuntimeApiException(
                HttpStatus.valueOf(exception.getStatusCode().value()),
                "runtime_request_failed",
                "Runtime request failed."
        );
    }

    private BackendRuntimeErrorResponse readBackendRuntimeError(HttpClientErrorException exception) {
        String responseBody = exception.getResponseBodyAsString();
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }

        try {
            return objectMapper.readValue(responseBody, BackendRuntimeErrorResponse.class);
        } catch (JsonProcessingException ignored) {
            return null;
        }
    }

    private List<ApiFieldErrorResponse> mapFieldErrors(BackendRuntimeErrorResponse backendError) {
        if (backendError.fieldErrors() == null) {
            return List.of();
        }

        return backendError.fieldErrors().stream()
                .filter(fieldError -> fieldError.field() != null && !fieldError.field().isBlank())
                .map(fieldError -> new ApiFieldErrorResponse(fieldError.field(), fieldError.message()))
                .toList();
    }

    private String fallbackMessage(HttpClientErrorException exception, String defaultNotFoundMessage) {
        if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            return defaultNotFoundMessage;
        }
        if (exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
            return "Runtime record request failed validation.";
        }
        if (exception.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
            return "Template is not runtime-usable in its current lifecycle state.";
        }
        return "Runtime request failed.";
    }

    private RuntimeRecordResponse toRuntimeRecordResponse(BackendRuntimeRecordSummaryResponse backendResponse) {
        return new RuntimeRecordResponse(
                backendResponse.publicId(),
                backendResponse.templateId(),
                backendResponse.templateVersion(),
                backendResponse.recordType(),
                backendResponse.status(),
                backendResponse.createdBy(),
                backendResponse.ownedBy(),
                backendResponse.createdAt(),
                backendResponse.fieldValues()
        );
    }

    private RuntimeRecordResponse toRuntimeRecordResponse(BackendRuntimeRecordDetailResponse backendResponse) {
        return new RuntimeRecordResponse(
                backendResponse.publicId(),
                backendResponse.templateId(),
                backendResponse.templateVersion(),
                backendResponse.recordType(),
                backendResponse.status(),
                backendResponse.createdBy(),
                backendResponse.ownedBy(),
                backendResponse.createdAt(),
                backendResponse.fieldValues()
        );
    }

    private RuntimeRecordResponse toRuntimeRecordResponse(BackendRuntimeRecordResponse backendResponse) {
        return new RuntimeRecordResponse(
                backendResponse.publicId(),
                backendResponse.templateId(),
                backendResponse.templateVersion(),
                backendResponse.recordType(),
                backendResponse.status(),
                backendResponse.createdBy(),
                backendResponse.ownedBy(),
                backendResponse.createdAt(),
                backendResponse.fieldValues()
        );
    }

    private RuntimeTimelineItemResponse toTimelineItemResponse(BackendRuntimeTimelineItemResponse backendResponse) {
        return new RuntimeTimelineItemResponse(
                backendResponse.type(),
                backendResponse.createdAt(),
                backendResponse.actor(),
                backendResponse.message(),
                backendResponse.metadata()
        );
    }
}
