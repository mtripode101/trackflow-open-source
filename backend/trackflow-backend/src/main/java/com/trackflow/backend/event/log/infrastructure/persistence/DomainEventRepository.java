package com.trackflow.backend.event.log.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes persisted domain events.
 */
public interface DomainEventRepository extends JpaRepository<DomainEventEntity, String> {
}

