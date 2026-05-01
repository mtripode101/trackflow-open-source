package com.trackflow.bff.jobsearch.api;

import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes lightweight Job Search metadata needed by the frontend.
 */
@RestController
@RequestMapping("/api/v1/job-search")
@Tag(name = "Job Search Metadata")
public class JobSearchMetadataController {

    private final JobSearchBffService jobSearchBffService;

    public JobSearchMetadataController(JobSearchBffService jobSearchBffService) {
        this.jobSearchBffService = jobSearchBffService;
    }

    @GetMapping("/template")
    @Operation(summary = "Get the seeded Job Search template metadata")
    public JobSearchTemplateResponse getTemplate() {
        return jobSearchBffService.getTemplate();
    }

    @GetMapping("/status-options")
    @Operation(summary = "List the allowed Job Search status options from the template")
    public List<JobSearchStatusOptionResponse> listStatusOptions() {
        return jobSearchBffService.listStatusOptions();
    }
}
