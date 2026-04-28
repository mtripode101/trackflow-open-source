package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes record status changes.
 */
public interface RecordStatusRepository extends JpaRepository<RecordStatusEntity, String> {

    Optional<RecordStatusEntity> findFirstByRecordIdOrderByChangedAtDesc(String recordId);

    List<RecordStatusEntity> findByRecordIdInOrderByChangedAtDesc(List<String> recordIds);
}
