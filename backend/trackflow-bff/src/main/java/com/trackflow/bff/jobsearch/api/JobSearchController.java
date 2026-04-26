package com.trackflow.bff.jobsearch.api;

import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a Job Search application")
    public ApplicationResponse createApplication(@Valid @RequestBody CreateApplicationRequest request) {
        return jobSearchBffService.createApplication(request);
    }
}

