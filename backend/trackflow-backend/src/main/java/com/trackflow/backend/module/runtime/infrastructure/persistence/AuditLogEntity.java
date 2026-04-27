package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * Stores the MVP audit trail entry.
 */
@Entity
@Table(name = "audit_logs", schema = "module_runtime")
public class AuditLogEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(name = "module_instance_id", nullable = false)
    private String moduleInstanceId;

    @Column(name = "record_id", nullable = false)
    private String recordId;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "actor_id", nullable = false)
    private String actorId;

    @Column(name = "correlation_id", nullable = false)
    private String correlationId;

    @Column(name = "message", nullable = false)
    private String message;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected AuditLogEntity() {
    }

    public AuditLogEntity(String id, String workspaceId, String moduleInstanceId, String recordId, String action,
                          String actorId, String correlationId, String message, OffsetDateTime createdAt) {
        this.id = id;
        this.workspaceId = workspaceId;
        this.moduleInstanceId = moduleInstanceId;
        this.recordId = recordId;
        this.action = action;
        this.actorId = actorId;
        this.correlationId = correlationId;
        this.message = message;
        this.createdAt = createdAt;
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

    public String getRecordId() {
        return recordId;
    }

    public String getAction() {
        return action;
    }

    public String getActorId() {
        return actorId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getMessage() {
        return message;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
