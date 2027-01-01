package com.trackflow.backend.architecture.fixtures.invalid;

import com.trackflow.backend.module.runtime.application.facade.DefaultApplicationFacade;

public class InvalidConcreteFacadeDependencyController {

    private final DefaultApplicationFacade applicationFacade;

    public InvalidConcreteFacadeDependencyController(DefaultApplicationFacade applicationFacade) {
        this.applicationFacade = applicationFacade;
    }
}
