package com.trackflow.bff.jobsearch.application;

import com.trackflow.bff.jobsearch.api.ApplicationNoteResponse;
import com.trackflow.bff.jobsearch.api.ApplicationResponse;
import com.trackflow.bff.jobsearch.api.ApplicationStatusResponse;
import com.trackflow.bff.jobsearch.api.ApplicationSummaryResponse;
import com.trackflow.bff.jobsearch.api.ApplicationTimelineEntryResponse;
import com.trackflow.bff.jobsearch.api.ChangeApplicationStatusRequest;
import com.trackflow.bff.jobsearch.api.CreateApplicationNoteRequest;
import com.trackflow.bff.jobsearch.api.CreateApplicationRequest;
import com.trackflow.bff.jobsearch.api.JobSearchStatusOptionResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

/**
 * Coordinates frontend-facing Job Search calls and forwards them to the backend.
 */
@Service
public class JobSearchBffService {

    private final RestClient restClient;
    private final JobSearchMvpContext mvpContext;
    private final JobSearchStatusCatalog statusCatalog;

    public JobSearchBffService(
            RestClient.Builder restClientBuilder,
            JobSearchMvpContext mvpContext,
            JobSearchStatusCatalog statusCatalog,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.mvpContext = mvpContext;
        this.statusCatalog = statusCatalog;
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
                mvpContext.workspaceId(),
                mvpContext.moduleInstanceId(),
                request.company(),
                request.role(),
                request.jobLink(),
                request.notes(),
                mvpContext.actorId(),
                correlationId
        );

        ResponseEntity<ApplicationResponse> response = restClient.post()
                .uri("/api/v1/internal/job-search/applications")
                .body(backendRequest)
                .retrieve()
                .toEntity(ApplicationResponse.class);

        return response.getBody();
    }

    /**
     * Lists Job Search applications for the fixed MVP runtime context.
     *
     * @return the application list
     */
    public List<ApplicationSummaryResponse> listApplications() {
        List<BackendRecordListItemResponse> backendItems = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/internal/job-search/applications")
                        .queryParam("workspaceId", mvpContext.workspaceId())
                        .queryParam("moduleInstanceId", mvpContext.moduleInstanceId())
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<BackendRecordListItemResponse>>() {
                });

        if (backendItems == null) {
            return List.of();
        }

        return backendItems.stream()
                .map(item -> new ApplicationSummaryResponse(
                        item.recordId(),
                        item.publicId(),
                        item.title(),
                        item.fields().get("company"),
                        item.fields().get("role"),
                        item.status(),
                        item.createdAt(),
                        item.updatedAt()
                ))
                .toList();
    }

    /**
     * Returns the fixed MVP Job Search statuses exposed to the frontend.
     * The backend runtime stays generic, while the BFF owns the product-facing vocabulary.
     */
    public List<JobSearchStatusOptionResponse> listStatusOptions() {
        return statusCatalog.listOptions();
    }

    /**
     * Changes the status of one Job Search application.
     *
     * @param applicationId the application identifier
     * @param request the incoming request
     * @return the changed status response
     */
    public ApplicationStatusResponse changeApplicationStatus(
            String applicationId,
            ChangeApplicationStatusRequest request
    ) {
        if (!statusCatalog.supports(request.targetStatus())) {
            throw new IllegalArgumentException(
                    "Unsupported Job Search status. Allowed values: saved, applied, interview, offer, rejected."
            );
        }

        String correlationId = UUID.randomUUID().toString();

        BackendChangeRecordStatusRequest backendRequest = new BackendChangeRecordStatusRequest(
                mvpContext.workspaceId(),
                mvpContext.moduleInstanceId(),
                request.targetStatus(),
                mvpContext.actorId(),
                correlationId
        );

        ResponseEntity<BackendRecordStatusResponse> response = restClient.post()
                .uri("/api/v1/internal/records/{recordId}/status-changes", applicationId)
                .body(backendRequest)
                .retrieve()
                .toEntity(BackendRecordStatusResponse.class);

        BackendRecordStatusResponse body = response.getBody();
        if (body == null) {
            throw new IllegalStateException("Backend returned an empty status change response.");
        }

        return new ApplicationStatusResponse(
                body.recordId(),
                body.previousStatus(),
                body.currentStatus(),
                body.changedAt()
        );
    }

    /**
     * Adds a note to one Job Search application.
     *
     * @param applicationId the application identifier
     * @param request the incoming request
     * @return the created note response
     */
    public ApplicationNoteResponse addApplicationNote(
            String applicationId,
            CreateApplicationNoteRequest request
    ) {
        String correlationId = UUID.randomUUID().toString();

        BackendCreateNoteRequest backendRequest = new BackendCreateNoteRequest(
                mvpContext.workspaceId(),
                mvpContext.moduleInstanceId(),
                request.text(),
                mvpContext.actorId(),
                correlationId
        );

        ResponseEntity<BackendNoteResponse> response = restClient.post()
                .uri("/api/v1/internal/records/{recordId}/notes", applicationId)
                .body(backendRequest)
                .retrieve()
                .toEntity(BackendNoteResponse.class);

        BackendNoteResponse body = response.getBody();
        if (body == null) {
            throw new IllegalStateException("Backend returned an empty note response.");
        }

        return new ApplicationNoteResponse(
                body.noteId(),
                body.recordId(),
                body.text(),
                body.createdAt()
        );
    }

    /**
     * Gets the timeline entries of one Job Search application.
     *
     * @param applicationId the application identifier
     * @return the timeline entries
     */
    public List<ApplicationTimelineEntryResponse> getApplicationTimeline(String applicationId) {
        List<BackendTimelineEntryResponse> backendEntries = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/internal/records/{recordId}/timeline")
                        .queryParam("workspaceId", mvpContext.workspaceId())
                        .queryParam("moduleInstanceId", mvpContext.moduleInstanceId())
                        .build(applicationId))
                .retrieve()
                .body(new ParameterizedTypeReference<List<BackendTimelineEntryResponse>>() {
                });

        if (backendEntries == null) {
            return List.of();
        }

        return backendEntries.stream()
                .map(entry -> new ApplicationTimelineEntryResponse(
                        entry.entryId(),
                        entry.entryType(),
                        entry.source(),
                        entry.occurredAt(),
                        entry.title(),
                        entry.description()
                ))
                .toList();
    }
}
