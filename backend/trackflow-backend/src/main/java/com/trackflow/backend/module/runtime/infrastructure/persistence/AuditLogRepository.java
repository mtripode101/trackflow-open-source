package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes audit entries.
 */
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, String> {

    List<AuditLogEntity> findByRecordIdOrderByCreatedAtDesc(String recordId);
}
