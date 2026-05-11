package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads persisted template definitions.
 */
public interface TemplateDefinitionRepository extends JpaRepository<TemplateDefinitionEntity, String> {

    Optional<TemplateDefinitionEntity> findFirstByTemplateIdAndActiveTrueOrderByTemplateVersionDesc(String templateId);

    List<TemplateDefinitionEntity> findByActiveTrueOrderByNameAscTemplateVersionAsc();
}
