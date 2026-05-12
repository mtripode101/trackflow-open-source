package com.trackflow.backend.module.runtime.application;

/**
 * Defines the persisted lifecycle states for template definitions.
 */
public enum TemplateLifecycleStatus {
    DRAFT("draft"),
    ACTIVE("active"),
    ARCHIVED("archived");

    private final String value;

    TemplateLifecycleStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public boolean isMutable() {
        return this == DRAFT;
    }

    public static TemplateLifecycleStatus fromPersistenceValue(String value) {
        for (TemplateLifecycleStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }

        throw new IllegalArgumentException("Unsupported template lifecycle status: " + value);
    }
}
