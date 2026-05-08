package com.trackflow.backend.coreplatform.auth.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes per-user runtime contexts.
 */
public interface UserRuntimeContextRepository extends JpaRepository<UserRuntimeContextEntity, String> {

    Optional<UserRuntimeContextEntity> findByUserIdAndTemplateId(String userId, String templateId);
}
