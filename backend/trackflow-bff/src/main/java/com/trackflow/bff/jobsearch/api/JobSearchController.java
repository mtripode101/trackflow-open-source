package com.trackflow.bff.jobsearch.api;

import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes frontend-facing Job Search endpoints.
 */
@RestController
@RequestMapping("/api/v1/job-search/applications")
@Tag(name = "Job Search")
public class JobSearchController {

    private final JobSearchBffService jobSearchBffService;

    public JobSearchController(JobSearchBffService jobSearchBffService) {
        this.jobSearchBffService = jobSearchBffService;
    }

    @GetMapping
    @Operation(summary = "List Job Search applications")
    public List<ApplicationSummaryResponse> listApplications() {
        return jobSearchBffService.listApplications();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a Job Search application")
    public ApplicationResponse createApplication(@Valid @RequestBody CreateApplicationRequest request) {
        return jobSearchBffService.createApplication(request);
    }

    @PostMapping("/{applicationId}/status-changes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Change the status of a Job Search application")
    public ApplicationStatusResponse changeApplicationStatus(
            @PathVariable String applicationId,
            @Valid @RequestBody ChangeApplicationStatusRequest request
    ) {
        return jobSearchBffService.changeApplicationStatus(applicationId, request);
    }

    @PostMapping("/{applicationId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a note to a Job Search application")
    public ApplicationNoteResponse addApplicationNote(
            @PathVariable String applicationId,
            @Valid @RequestBody CreateApplicationNoteRequest request
    ) {
        return jobSearchBffService.addApplicationNote(applicationId, request);
    }

    @GetMapping("/{applicationId}/timeline")
    @Operation(summary = "Get the timeline of a Job Search application")
    public List<ApplicationTimelineEntryResponse> getApplicationTimeline(@PathVariable String applicationId) {
        return jobSearchBffService.getApplicationTimeline(applicationId);
    }
}
