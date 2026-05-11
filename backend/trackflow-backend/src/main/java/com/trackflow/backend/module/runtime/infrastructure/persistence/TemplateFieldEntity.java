package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Stores one persisted template field row.
 */
@Entity
@Table(name = "template_fields", schema = "module_runtime")
public class TemplateFieldEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "template_definition_id", nullable = false, length = 64)
    private String templateDefinitionId;

    @Column(name = "field_key", nullable = false, length = 64)
    private String fieldKey;

    @Column(name = "label", nullable = false, length = 128)
    private String label;

    @Column(name = "field_type", nullable = false, length = 64)
    private String fieldType;

    @Column(name = "required", nullable = false)
    private boolean required;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected TemplateFieldEntity() {
    }

    public TemplateFieldEntity(
            String id,
            String templateDefinitionId,
            String fieldKey,
            String label,
            String fieldType,
            boolean required,
            int displayOrder
    ) {
        this.id = id;
        this.templateDefinitionId = templateDefinitionId;
        this.fieldKey = fieldKey;
        this.label = label;
        this.fieldType = fieldType;
        this.required = required;
        this.displayOrder = displayOrder;
    }

    public String getId() {
        return id;
    }

    public String getTemplateDefinitionId() {
        return templateDefinitionId;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public String getLabel() {
        return label;
    }

    public String getFieldType() {
        return fieldType;
    }

    public boolean isRequired() {
        return required;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
