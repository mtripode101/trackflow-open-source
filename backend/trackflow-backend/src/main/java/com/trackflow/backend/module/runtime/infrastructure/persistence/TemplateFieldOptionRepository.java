package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads persisted static template field options.
 */
public interface TemplateFieldOptionRepository extends JpaRepository<TemplateFieldOptionEntity, String> {

    List<TemplateFieldOptionEntity> findByTemplateFieldIdInOrderByDisplayOrderAsc(List<String> templateFieldIds);

    List<TemplateFieldOptionEntity> findByTemplateFieldIdOrderByDisplayOrderAsc(String templateFieldId);

    void deleteByTemplateFieldIdIn(List<String> templateFieldIds);
}
