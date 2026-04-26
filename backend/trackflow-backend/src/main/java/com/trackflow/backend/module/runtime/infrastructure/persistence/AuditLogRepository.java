package com.trackflow.backend.module.runtime.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes audit entries.
 */
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, String> {
}

