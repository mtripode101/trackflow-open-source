package com.trackflow.backend.event.log.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes persisted domain events.
 */
public interface DomainEventRepository extends JpaRepository<DomainEventEntity, String> {

    List<DomainEventEntity> findByRecordIdOrderByOccurredAtDesc(String recordId);
}
