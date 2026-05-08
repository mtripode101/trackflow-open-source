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
import com.trackflow.bff.jobsearch.api.JobSearchTemplateFieldResponse;
import com.trackflow.bff.jobsearch.api.JobSearchTemplateResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Coordinates frontend-facing Job Search calls and forwards them to the backend.
 */
@Service
public class JobSearchBffService {

    private final RestClient restClient;
    private final JobSearchTemplateContext jobSearchTemplateContext;
    private final AuthenticatedRuntimeContextResolver runtimeContextResolver;

    public JobSearchBffService(
            RestClient.Builder restClientBuilder,
            JobSearchTemplateContext jobSearchTemplateContext,
            AuthenticatedRuntimeContextResolver runtimeContextResolver,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.jobSearchTemplateContext = jobSearchTemplateContext;
        this.runtimeContextResolver = runtimeContextResolver;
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
        AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve();

        BackendCreateApplicationRequest backendRequest = new BackendCreateApplicationRequest(
                runtimeContext.workspaceId(),
                runtimeContext.moduleInstanceId(),
                request.company(),
                request.role(),
                request.jobLink(),
                request.notes(),
                runtimeContext.actorId(),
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
        AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve();
        List<BackendRecordListItemResponse> backendItems = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/internal/job-search/applications")
                        .queryParam("workspaceId", runtimeContext.workspaceId())
                        .queryParam("moduleInstanceId", runtimeContext.moduleInstanceId())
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
     * Returns the seeded Job Search template exposed to the frontend.
     * Sprint 5 keeps the UI simple while proving the flow is backed by template metadata.
     */
    public JobSearchTemplateResponse getTemplate() {
        BackendTemplateResponse backendTemplate = restClient.get()
                .uri("/api/v1/internal/templates/{templateId}", jobSearchTemplateContext.templateId())
                .retrieve()
                .body(BackendTemplateResponse.class);

        if (backendTemplate == null) {
            throw new IllegalStateException("Backend returned an empty template response.");
        }

        return new JobSearchTemplateResponse(
                backendTemplate.templateId(),
                backendTemplate.name(),
                backendTemplate.description(),
                backendTemplate.fields().stream()
                        .map(field -> new JobSearchTemplateFieldResponse(
                                field.key(),
                                field.label(),
                                field.type(),
                                field.required()
                        ))
                        .toList(),
                backendTemplate.statuses().stream()
                        .map(status -> new JobSearchStatusOptionResponse(status.value(), status.label()))
                        .toList()
        );
    }

    /**
     * Returns Job Search statuses from template metadata instead of a separate status list.
     */
    public List<JobSearchStatusOptionResponse> listStatusOptions() {
        return getTemplate().statuses();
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
        List<JobSearchStatusOptionResponse> statusOptions = listStatusOptions();

        if (!supportsStatus(statusOptions, request.targetStatus())) {
            throw new IllegalArgumentException(
                    "Unsupported Job Search status. Allowed values: " + allowedStatusValues(statusOptions) + "."
            );
        }

        String correlationId = UUID.randomUUID().toString();
        AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve();

        BackendChangeRecordStatusRequest backendRequest = new BackendChangeRecordStatusRequest(
                runtimeContext.workspaceId(),
                runtimeContext.moduleInstanceId(),
                request.targetStatus(),
                runtimeContext.actorId(),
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
        AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve();

        BackendCreateNoteRequest backendRequest = new BackendCreateNoteRequest(
                runtimeContext.workspaceId(),
                runtimeContext.moduleInstanceId(),
                request.text(),
                runtimeContext.actorId(),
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
        AuthenticatedRuntimeContext runtimeContext = runtimeContextResolver.resolve();
        List<BackendTimelineEntryResponse> backendEntries = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/internal/records/{recordId}/timeline")
                        .queryParam("workspaceId", runtimeContext.workspaceId())
                        .queryParam("moduleInstanceId", runtimeContext.moduleInstanceId())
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

    private boolean supportsStatus(List<JobSearchStatusOptionResponse> statusOptions, String status) {
        return statusOptions.stream().anyMatch(option -> option.value().equals(status));
    }

    private String allowedStatusValues(List<JobSearchStatusOptionResponse> statusOptions) {
        return String.join(", ", statusOptions.stream().map(JobSearchStatusOptionResponse::value).toList());
    }
}
