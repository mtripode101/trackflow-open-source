package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * Stores a first-class runtime note attached to a record.
 */
@Entity
@Table(name = "notes", schema = "module_runtime")
public class NoteEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(name = "module_instance_id", nullable = false)
    private String moduleInstanceId;

    @Column(name = "record_id", nullable = false)
    private String recordId;

    @Column(name = "text", nullable = false, columnDefinition = "text")
    private String text;

    @Column(name = "actor_id", nullable = false)
    private String actorId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected NoteEntity() {
    }

    public NoteEntity(
            String id,
            String workspaceId,
            String moduleInstanceId,
            String recordId,
            String text,
            String actorId,
            OffsetDateTime createdAt
    ) {
        this.id = id;
        this.workspaceId = workspaceId;
        this.moduleInstanceId = moduleInstanceId;
        this.recordId = recordId;
        this.text = text;
        this.actorId = actorId;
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

    public String getText() {
        return text;
    }

    public String getActorId() {
        return actorId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
