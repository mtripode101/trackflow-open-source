package com.trackflow.bff.jobsearch.application;

import com.trackflow.bff.jobsearch.api.ApplicationResponse;
import com.trackflow.bff.jobsearch.api.CreateApplicationRequest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Coordinates frontend-facing Job Search calls and forwards them to the backend.
 */
@Service
public class JobSearchBffService {

    private final RestClient restClient;

    public JobSearchBffService(@Value("${trackflow.backend.base-url}") String backendBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(backendBaseUrl)
                .build();
    }

    /**
     * Creates a Job Search application through the backend.
     *
     * @param request the incoming frontend request
     * @return the created application response
     */
    public ApplicationResponse createApplication(CreateApplicationRequest request) {
        String correlationId = UUID.randomUUID().toString();
        String userId = "debug-user-001";

        BackendCreateApplicationRequest backendRequest = new BackendCreateApplicationRequest(
                request.workspaceId(),
                request.company(),
                request.role(),
                request.jobLink(),
                request.notes(),
                userId,
                correlationId
        );

        ResponseEntity<ApplicationResponse> response = restClient.post()
                .uri("/internal/job-search/applications")
                .body(backendRequest)
                .retrieve()
                .toEntity(ApplicationResponse.class);

        return response.getBody();
    }
}

