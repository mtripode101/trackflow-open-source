package com.trackflow.backend.module.runtime.api;

import com.trackflow.backend.module.runtime.application.facade.ApplicationFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes backend endpoints for the Job Search runtime flow.
 */
@RestController
@RequestMapping("/api/v1/internal/job-search/applications")
@Tag(name = "Job Search Applications")
public class ApplicationController {

    private final ApplicationFacade applicationFacade;

    public ApplicationController(ApplicationFacade applicationFacade) {
        this.applicationFacade = applicationFacade;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new application record")
    public ApplicationResponse createApplication(@Valid @RequestBody CreateApplicationRequest request) {
        return applicationFacade.createApplication(request);
    }

    @GetMapping
    @Operation(summary = "List application records for the seeded Job Search template")
    public List<RecordListItemResponse> listApplications(
            @RequestParam String workspaceId,
            @RequestParam String moduleInstanceId
    ) {
        return applicationFacade.listApplications(workspaceId, moduleInstanceId);
    }
}
