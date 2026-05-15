package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes record field values.
 */
public interface RecordFieldValueRepository extends JpaRepository<RecordFieldValueEntity, String> {

    List<RecordFieldValueEntity> findByRecordIdIn(List<String> recordIds);

    void deleteByRecordId(String recordId);
}
