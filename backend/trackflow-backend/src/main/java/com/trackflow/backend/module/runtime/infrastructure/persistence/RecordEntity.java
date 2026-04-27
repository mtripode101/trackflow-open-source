package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * Stores the main runtime record.
 */
@Entity
@Table(name = "records", schema = "module_runtime")
public class RecordEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(name = "module_instance_id", nullable = false)
    private String moduleInstanceId;

    @Column(name = "record_type", nullable = false)
    private String recordType;

    @Column(name = "public_id", nullable = false)
    private String publicId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "deleted", nullable = false)
    private boolean deleted;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    protected RecordEntity() {
    }

    public RecordEntity(String id, String workspaceId, String moduleInstanceId, String recordType, String publicId,
                        String title, boolean deleted, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                        OffsetDateTime deletedAt) {
        this.id = id;
        this.workspaceId = workspaceId;
        this.moduleInstanceId = moduleInstanceId;
        this.recordType = recordType;
        this.publicId = publicId;
        this.title = title;
        this.deleted = deleted;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public String getId() {
        return id;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public String getModuleInstanceId() {
        return moduleInstanceId;
    }

    public String getRecordType() {
        return recordType;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getTitle() {
        return title;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public OffsetDateTime getDeletedAt() {
        return deletedAt;
    }

    public void touch(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
