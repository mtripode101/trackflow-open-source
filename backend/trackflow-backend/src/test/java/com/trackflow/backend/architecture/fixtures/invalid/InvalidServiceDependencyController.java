package com.trackflow.backend.architecture.fixtures.invalid;

import com.trackflow.backend.module.runtime.application.ApplicationService;

public class InvalidServiceDependencyController {

    private final ApplicationService applicationService;

    public InvalidServiceDependencyController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }
}
