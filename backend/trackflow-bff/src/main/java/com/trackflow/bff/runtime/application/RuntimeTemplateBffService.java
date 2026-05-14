package com.trackflow.bff.runtime.application;

import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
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

    public RuntimeTemplateBffService(
            RestClient.Builder restClientBuilder,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.restClient = restClientBuilder
                .baseUrl(backendBaseUrl)
                .build();
    }

    public RuntimeRecordListResponse listRecords(String templateId) {
        try {
            ResponseEntity<BackendRuntimeRecordListResponse> response = restClient.get()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records", templateId)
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
        } catch (HttpClientErrorException.NotFound exception) {
            throw new RuntimeApiException(HttpStatus.NOT_FOUND, "template_not_found", "Template not found.");
        } catch (HttpClientErrorException.BadRequest exception) {
            throw new RuntimeApiException(
                    HttpStatus.BAD_REQUEST,
                    "validation_error",
                    "Runtime record request failed validation."
            );
        } catch (HttpClientErrorException.Conflict exception) {
            throw new RuntimeApiException(
                    HttpStatus.CONFLICT,
                    "template_not_runtime_usable",
                    "Template is not runtime-usable in its current lifecycle state."
            );
        }
    }

    public RuntimeRecordResponse getRecord(String templateId, String publicId) {
        try {
            ResponseEntity<BackendRuntimeRecordDetailResponse> response = restClient.get()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records/{publicId}", templateId, publicId)
                    .retrieve()
                    .toEntity(BackendRuntimeRecordDetailResponse.class);

            BackendRuntimeRecordDetailResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime record detail response.");
            }

            return toRuntimeRecordResponse(body);
        } catch (HttpClientErrorException.NotFound exception) {
            String responseBody = exception.getResponseBodyAsString();
            if (responseBody.contains("Runtime record not found")) {
                throw new RuntimeApiException(HttpStatus.NOT_FOUND, "runtime_record_not_found", "Runtime record not found.");
            }

            throw new RuntimeApiException(HttpStatus.NOT_FOUND, "template_not_found", "Template not found.");
        } catch (HttpClientErrorException.BadRequest exception) {
            throw new RuntimeApiException(
                    HttpStatus.BAD_REQUEST,
                    "validation_error",
                    "Runtime record request failed validation."
            );
        } catch (HttpClientErrorException.Conflict exception) {
            throw new RuntimeApiException(
                    HttpStatus.CONFLICT,
                    "template_not_runtime_usable",
                    "Template is not runtime-usable in its current lifecycle state."
            );
        }
    }

    public RuntimeRecordResponse createRecord(String templateId, CreateRuntimeRecordRequest request) {
        try {
            ResponseEntity<BackendRuntimeRecordResponse> response = restClient.post()
                    .uri("/api/v1/internal/runtime/templates/{templateId}/records", templateId)
                    .body(new BackendCreateRuntimeRecordRequest(request.fieldValues()))
                    .retrieve()
                    .toEntity(BackendRuntimeRecordResponse.class);

            BackendRuntimeRecordResponse body = response.getBody();
            if (body == null) {
                throw new IllegalStateException("Backend returned an empty runtime record response.");
            }

            return toRuntimeRecordResponse(body);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new RuntimeApiException(HttpStatus.NOT_FOUND, "template_not_found", "Template not found.");
        } catch (HttpClientErrorException.BadRequest exception) {
            throw new RuntimeApiException(
                    HttpStatus.BAD_REQUEST,
                    "validation_error",
                    "Runtime record request failed validation."
            );
        } catch (HttpClientErrorException.Conflict exception) {
            throw new RuntimeApiException(
                    HttpStatus.CONFLICT,
                    "template_not_runtime_usable",
                    "Template is not runtime-usable in its current lifecycle state."
            );
        }
    }

    private RuntimeRecordResponse toRuntimeRecordResponse(BackendRuntimeRecordSummaryResponse backendResponse) {
        return new RuntimeRecordResponse(
                backendResponse.publicId(),
                backendResponse.templateId(),
                backendResponse.templateVersion(),
                backendResponse.recordType(),
                backendResponse.status(),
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
                backendResponse.createdAt(),
                backendResponse.fieldValues()
        );
    }
}
