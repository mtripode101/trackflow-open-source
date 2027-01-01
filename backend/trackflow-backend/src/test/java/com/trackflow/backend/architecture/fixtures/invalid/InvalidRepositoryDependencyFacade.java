package com.trackflow.backend.architecture.fixtures.invalid;

import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;

public class InvalidRepositoryDependencyFacade {

    private final RecordRepository recordRepository;

    public InvalidRepositoryDependencyFacade(RecordRepository recordRepository) {
        this.recordRepository = recordRepository;
    }
}
