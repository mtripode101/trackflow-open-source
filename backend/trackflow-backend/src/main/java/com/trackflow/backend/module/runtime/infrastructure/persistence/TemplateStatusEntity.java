package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Stores one persisted template status row.
 */
@Entity
@Table(name = "template_statuses", schema = "module_runtime")
public class TemplateStatusEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "template_definition_id", nullable = false, length = 64)
    private String templateDefinitionId;

    @Column(name = "status_value", nullable = false, length = 64)
    private String statusValue;

    @Column(name = "label", nullable = false, length = 128)
    private String label;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected TemplateStatusEntity() {
    }

    public TemplateStatusEntity(
            String id,
            String templateDefinitionId,
            String statusValue,
            String label,
            int displayOrder
    ) {
        this.id = id;
        this.templateDefinitionId = templateDefinitionId;
        this.statusValue = statusValue;
        this.label = label;
        this.displayOrder = displayOrder;
    }

    public String getId() {
        return id;
    }

    public String getTemplateDefinitionId() {
        return templateDefinitionId;
    }

    public String getStatusValue() {
        return statusValue;
    }

    public String getLabel() {
        return label;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
