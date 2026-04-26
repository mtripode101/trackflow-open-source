package com.trackflow.backend.module.runtime.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes record field values.
 */
public interface RecordFieldValueRepository extends JpaRepository<RecordFieldValueEntity, String> {
}

