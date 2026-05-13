package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads persisted template definitions.
 */
public interface TemplateDefinitionRepository extends JpaRepository<TemplateDefinitionEntity, String> {

    boolean existsByTemplateId(String templateId);

    Optional<TemplateDefinitionEntity> findFirstByTemplateIdOrderByTemplateVersionDesc(String templateId);

    Optional<TemplateDefinitionEntity> findFirstByTemplateIdAndLifecycleStatusAndActiveTrueOrderByTemplateVersionDesc(
            String templateId,
            String lifecycleStatus
    );

    Optional<TemplateDefinitionEntity> findFirstByTemplateIdAndLifecycleStatusOrderByTemplateVersionDesc(
            String templateId,
            String lifecycleStatus
    );

    List<TemplateDefinitionEntity> findByLifecycleStatusAndActiveTrueOrderByNameAscTemplateVersionAsc(String lifecycleStatus);
}
