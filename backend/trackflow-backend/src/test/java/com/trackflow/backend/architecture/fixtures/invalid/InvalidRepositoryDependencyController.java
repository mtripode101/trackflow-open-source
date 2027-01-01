package com.trackflow.backend.architecture.fixtures.invalid;

import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;

public class InvalidRepositoryDependencyController {

    private final RecordRepository recordRepository;

    public InvalidRepositoryDependencyController(RecordRepository recordRepository) {
        this.recordRepository = recordRepository;
    }
}
