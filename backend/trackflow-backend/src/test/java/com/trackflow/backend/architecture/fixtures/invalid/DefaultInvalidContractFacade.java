package com.trackflow.backend.architecture.fixtures.invalid;

interface InvalidContractFacade {
    void execute();
}

public class DefaultInvalidContractFacade {

    public void execute() {
        // Intentionally does not implement InvalidContractFacade.
    }
}
