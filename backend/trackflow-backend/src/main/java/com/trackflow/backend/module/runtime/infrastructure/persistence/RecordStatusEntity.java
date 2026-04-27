package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * Stores the current status write for a runtime record.
 */
@Entity
@Table(name = "record_statuses", schema = "module_runtime")
public class RecordStatusEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "record_id", nullable = false)
    private String recordId;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "changed_at", nullable = false)
    private OffsetDateTime changedAt;

    @Column(name = "actor_id", nullable = false)
    private String actorId;

    protected RecordStatusEntity() {
    }

    public RecordStatusEntity(String id, String recordId, String status, OffsetDateTime changedAt, String actorId) {
        this.id = id;
        this.recordId = recordId;
        this.status = status;
        this.changedAt = changedAt;
        this.actorId = actorId;
    }

    public String getId() {
        return id;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getStatus() {
        return status;
    }

    public OffsetDateTime getChangedAt() {
        return changedAt;
    }

    public String getActorId() {
        return actorId;
    }
}
