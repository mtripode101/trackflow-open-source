package com.trackflow.backend.module.runtime.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Stores one persisted option row for a select template field.
 */
@Entity
@Table(name = "template_field_options", schema = "module_runtime")
public class TemplateFieldOptionEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "template_field_id", nullable = false, length = 64)
    private String templateFieldId;

    @Column(name = "option_value", nullable = false, length = 128)
    private String optionValue;

    @Column(name = "label", nullable = false, length = 128)
    private String label;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected TemplateFieldOptionEntity() {
    }

    public TemplateFieldOptionEntity(
            String id,
            String templateFieldId,
            String optionValue,
            String label,
            int displayOrder
    ) {
        this.id = id;
        this.templateFieldId = templateFieldId;
        this.optionValue = optionValue;
        this.label = label;
        this.displayOrder = displayOrder;
    }

    public String getId() {
        return id;
    }

    public String getTemplateFieldId() {
        return templateFieldId;
    }

    public String getOptionValue() {
        return optionValue;
    }

    public String getLabel() {
        return label;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
