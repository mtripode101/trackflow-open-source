package com.trackflow.backend.module.runtime.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes runtime records.
 */
public interface RecordRepository extends JpaRepository<RecordEntity, String> {
}

