package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * Stores a simple field value attached to a runtime record.
 */
@Entity
@Table(name = "record_field_values", schema = "module_runtime")
public class RecordFieldValueEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "record_id", nullable = false)
    private String recordId;

    @Column(name = "field_name", nullable = false)
    private String fieldName;

    @Column(name = "field_value", nullable = false, columnDefinition = "text")
    private String fieldValue;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected RecordFieldValueEntity() {
    }

    public RecordFieldValueEntity(String id, String recordId, String fieldName, String fieldValue, OffsetDateTime createdAt) {
        this.id = id;
        this.recordId = recordId;
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getFieldValue() {
        return fieldValue;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
