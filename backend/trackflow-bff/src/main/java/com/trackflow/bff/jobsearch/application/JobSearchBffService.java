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

    private static final String WORKSPACE_ID = "00000000-0000-0000-0000-000000000001";
    private static final String MODULE_INSTANCE_ID = "00000000-0000-0000-0000-000000000101";
    private static final String ACTOR_ID = "00000000-0000-0000-0000-000000000999";

    private final RestClient restClient;

    public JobSearchBffService(
            RestClient.Builder restClientBuilder,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.restClient = restClientBuilder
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

        BackendCreateApplicationRequest backendRequest = new BackendCreateApplicationRequest(
                WORKSPACE_ID,
                MODULE_INSTANCE_ID,
                request.company(),
                request.role(),
                request.jobLink(),
                request.notes(),
                ACTOR_ID,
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
