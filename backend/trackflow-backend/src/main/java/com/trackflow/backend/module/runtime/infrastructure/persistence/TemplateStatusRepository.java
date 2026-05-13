package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads persisted template statuses.
 */
public interface TemplateStatusRepository extends JpaRepository<TemplateStatusEntity, String> {

    List<TemplateStatusEntity> findByTemplateDefinitionIdOrderByDisplayOrderAsc(String templateDefinitionId);

    void deleteByTemplateDefinitionId(String templateDefinitionId);
}
