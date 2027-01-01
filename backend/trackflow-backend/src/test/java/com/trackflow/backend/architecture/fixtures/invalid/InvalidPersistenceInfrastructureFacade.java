package com.trackflow.backend.architecture.fixtures.invalid;

import jakarta.persistence.EntityManager;

public class InvalidPersistenceInfrastructureFacade {

    private final EntityManager entityManager;

    public InvalidPersistenceInfrastructureFacade(EntityManager entityManager) {
        this.entityManager = entityManager;
    }
}
