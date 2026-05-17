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

    @Column(name = "template_id")
    private String templateId;

    @Column(name = "template_version")
    private Integer templateVersion;

    @Column(name = "public_id", nullable = false)
    private String publicId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "owned_by")
    private String ownedBy;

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
        this(id, workspaceId, moduleInstanceId, recordType, null, null, publicId, title, null, null, deleted, createdAt, updatedAt, deletedAt);
    }

    public RecordEntity(
            String id,
            String workspaceId,
            String moduleInstanceId,
            String recordType,
            String templateId,
            Integer templateVersion,
            String publicId,
            String title,
            String createdBy,
            String ownedBy,
            boolean deleted,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            OffsetDateTime deletedAt
    ) {
        this.id = id;
        this.workspaceId = workspaceId;
        this.moduleInstanceId = moduleInstanceId;
        this.recordType = recordType;
        this.templateId = templateId;
        this.templateVersion = templateVersion;
        this.publicId = publicId;
        this.title = title;
        this.createdBy = createdBy;
        this.ownedBy = ownedBy;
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

    public String getTemplateId() {
        return templateId;
    }

    public Integer getTemplateVersion() {
        return templateVersion;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getTitle() {
        return title;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getOwnedBy() {
        return ownedBy;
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
