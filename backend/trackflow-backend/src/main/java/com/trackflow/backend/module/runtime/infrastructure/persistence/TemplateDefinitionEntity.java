package com.trackflow.backend.module.runtime.infrastructure.persistence;

import com.trackflow.backend.module.runtime.application.TemplateLifecycleStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Stores one persisted template definition row.
 */
@Entity
@Table(name = "template_definitions", schema = "module_runtime")
public class TemplateDefinitionEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "template_id", nullable = false, length = 64)
    private String templateId;

    @Column(name = "template_version", nullable = false)
    private int templateVersion;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "record_type", nullable = false, length = 64)
    private String recordType;

    @Column(name = "initial_status", nullable = false, length = 64)
    private String initialStatus;

    @Column(name = "system_defined", nullable = false)
    private boolean systemDefined;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "lifecycle_status", nullable = false, length = 32)
    private String lifecycleStatus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected TemplateDefinitionEntity() {
    }

    public TemplateDefinitionEntity(
            String id,
            String templateId,
            int templateVersion,
            String name,
            String description,
            String recordType,
            String initialStatus,
            boolean systemDefined,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this(
                id,
                templateId,
                templateVersion,
                name,
                description,
                recordType,
                initialStatus,
                systemDefined,
                active,
                active ? TemplateLifecycleStatus.ACTIVE.value() : TemplateLifecycleStatus.ARCHIVED.value(),
                createdAt,
                updatedAt
        );
    }

    public TemplateDefinitionEntity(
            String id,
            String templateId,
            int templateVersion,
            String name,
            String description,
            String recordType,
            String initialStatus,
            boolean systemDefined,
            boolean active,
            String lifecycleStatus,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.templateId = templateId;
        this.templateVersion = templateVersion;
        this.name = name;
        this.description = description;
        this.recordType = recordType;
        this.initialStatus = initialStatus;
        this.systemDefined = systemDefined;
        this.active = active;
        this.lifecycleStatus = lifecycleStatus;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public String getTemplateId() {
        return templateId;
    }

    public int getTemplateVersion() {
        return templateVersion;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getRecordType() {
        return recordType;
    }

    public String getInitialStatus() {
        return initialStatus;
    }

    public boolean isSystemDefined() {
        return systemDefined;
    }

    public boolean isActive() {
        return active;
    }

    public String getLifecycleStatus() {
        return lifecycleStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
