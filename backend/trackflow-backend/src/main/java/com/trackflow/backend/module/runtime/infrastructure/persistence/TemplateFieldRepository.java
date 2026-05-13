package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads persisted template fields.
 */
public interface TemplateFieldRepository extends JpaRepository<TemplateFieldEntity, String> {

    List<TemplateFieldEntity> findByTemplateDefinitionIdOrderByDisplayOrderAsc(String templateDefinitionId);

    void deleteByTemplateDefinitionId(String templateDefinitionId);
}
