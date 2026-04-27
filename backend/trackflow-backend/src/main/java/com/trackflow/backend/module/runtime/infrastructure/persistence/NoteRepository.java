package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes record notes.
 */
public interface NoteRepository extends JpaRepository<NoteEntity, String> {

    List<NoteEntity> findByRecordIdOrderByCreatedAtDesc(String recordId);
}
