package com.trackflow.backend.module.runtime.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes runtime records.
 */
public interface RecordRepository extends JpaRepository<RecordEntity, String> {

    Optional<RecordEntity> findByIdAndWorkspaceIdAndModuleInstanceIdAndDeletedFalse(
            String id,
            String workspaceId,
            String moduleInstanceId
    );

    List<RecordEntity> findByWorkspaceIdAndModuleInstanceIdAndRecordTypeAndDeletedFalseOrderByUpdatedAtDescCreatedAtDesc(
            String workspaceId,
            String moduleInstanceId,
            String recordType
    );

    List<RecordEntity> findByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndRecordTypeAndDeletedFalseOrderByCreatedAtDesc(
            String workspaceId,
            String moduleInstanceId,
            String templateId,
            String recordType
    );

    List<RecordEntity> findByWorkspaceIdAndModuleInstanceIdAndRecordTypeAndDeletedFalseOrderByCreatedAtDesc(
            String workspaceId,
            String moduleInstanceId,
            String recordType
    );

    Optional<RecordEntity> findFirstByWorkspaceIdAndModuleInstanceIdAndTemplateIdAndPublicIdAndDeletedFalse(
            String workspaceId,
            String moduleInstanceId,
            String templateId,
            String publicId
    );

    Optional<RecordEntity> findFirstByWorkspaceIdAndModuleInstanceIdAndPublicIdAndDeletedFalse(
            String workspaceId,
            String moduleInstanceId,
            String publicId
    );
}
