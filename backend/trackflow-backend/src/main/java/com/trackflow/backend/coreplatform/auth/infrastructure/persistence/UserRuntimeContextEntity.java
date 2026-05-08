package com.trackflow.backend.coreplatform.auth.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * Stores the runtime scope that one user should use for one seeded template.
 */
@Entity
@Table(name = "user_runtime_contexts", schema = "core_platform")
public class UserRuntimeContextEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(name = "module_instance_id", nullable = false)
    private String moduleInstanceId;

    @Column(name = "template_id", nullable = false)
    private String templateId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected UserRuntimeContextEntity() {
    }

    public UserRuntimeContextEntity(
            String id,
            String userId,
            String workspaceId,
            String moduleInstanceId,
            String templateId,
            OffsetDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.workspaceId = workspaceId;
        this.moduleInstanceId = moduleInstanceId;
        this.templateId = templateId;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public String getModuleInstanceId() {
        return moduleInstanceId;
    }

    public String getTemplateId() {
        return templateId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
