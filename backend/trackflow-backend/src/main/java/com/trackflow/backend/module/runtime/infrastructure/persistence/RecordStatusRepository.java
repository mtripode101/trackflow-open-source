package com.trackflow.backend.module.runtime.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes record status changes.
 */
public interface RecordStatusRepository extends JpaRepository<RecordStatusEntity, String> {
}

