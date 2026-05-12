package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Centralizes backend validation rules for persisted template definitions.
 */
@Service
public class TemplateDefinitionValidationService {

    private static final Set<String> SUPPORTED_FIELD_TYPES = Set.of(
            "text",
            "textarea",
            "url",
            "date",
            "number",
            "select"
    );

    private static final Set<String> RESERVED_FIELD_KEYS = Set.of(
            "id",
            "recordid",
            "workspaceid",
            "moduleinstanceid",
            "status",
            "createdat",
            "updatedat",
            "deleted"
    );

    private static final Pattern TEMPLATE_ID_PATTERN = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");
    private static final Pattern FIELD_KEY_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_-]*$");

    public void validate(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        validateActivation(definition, fields, statuses);
    }

    public void validateDraft(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        requireText(definition.getTemplateId(), "template_id is required.");
        requireSlugSafeTemplateId(definition.getTemplateId());
        requireText(definition.getName(), "name is required.");
        requireText(definition.getRecordType(), "record_type is required.");
        TemplateLifecycleStatus.fromPersistenceValue(definition.getLifecycleStatus());

        if (!statuses.isEmpty()) {
            requireText(definition.getInitialStatus(), "initial_status is required when statuses are supplied.");
        }

        validateStatuses(statuses, normalizeOptional(definition.getInitialStatus()), false);
        validateFields(fields, false);
    }

    public void validateActivation(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        requireText(definition.getTemplateId(), "template_id is required.");
        requireSlugSafeTemplateId(definition.getTemplateId());
        requireText(definition.getName(), "name is required.");
        requireText(definition.getRecordType(), "record_type is required.");
        requireText(definition.getInitialStatus(), "initial_status is required.");
        TemplateLifecycleStatus.fromPersistenceValue(definition.getLifecycleStatus());

        validateStatuses(statuses, definition.getInitialStatus().trim(), true);
        validateFields(fields, true);
    }

    public void assertMutable(TemplateDefinitionEntity definition) {
        TemplateLifecycleStatus lifecycleStatus = TemplateLifecycleStatus.fromPersistenceValue(definition.getLifecycleStatus());

        if (!lifecycleStatus.isMutable()) {
            throw new IllegalStateException(
                    "Only draft templates are editable. Current lifecycle status: " + lifecycleStatus.value() + "."
            );
        }
    }

    private void validateStatuses(
            List<TemplateStatusEntity> statuses,
            String initialStatus,
            boolean requireAtLeastOneStatus
    ) {
        if (statuses.isEmpty()) {
            if (requireAtLeastOneStatus) {
                throw new IllegalArgumentException("At least one status is required.");
            }
            return;
        }

        Set<String> normalizedStatuses = new HashSet<>();
        Set<Integer> statusDisplayOrders = new HashSet<>();
        boolean initialStatusExists = initialStatus.isBlank();

        for (TemplateStatusEntity status : statuses) {
            String statusValue = normalizeRequired(status.getStatusValue(), "status value is required.");
            String statusLabel = normalizeRequired(status.getLabel(), "status label is required.");
            int displayOrder = requirePositive(status.getDisplayOrder(), "status display_order must be greater than zero.");

            if (!normalizedStatuses.add(statusValue.toLowerCase())) {
                throw new IllegalArgumentException("Duplicate status values are not allowed.");
            }
            if (!statusDisplayOrders.add(displayOrder)) {
                throw new IllegalArgumentException("Duplicate status display_order values are not allowed.");
            }

            if (!initialStatus.isBlank() && statusValue.equalsIgnoreCase(initialStatus)) {
                initialStatusExists = true;
            }

            if (statusLabel.isBlank()) {
                throw new IllegalArgumentException("status label is required.");
            }
        }

        if (!initialStatusExists) {
            throw new IllegalArgumentException("initial_status must match one of the template statuses.");
        }
    }

    private void validateFields(List<TemplateFieldEntity> fields, boolean requireAtLeastOneField) {
        if (fields.isEmpty()) {
            if (requireAtLeastOneField) {
                throw new IllegalArgumentException("At least one field is required.");
            }
            return;
        }

        Set<String> normalizedFieldKeys = new HashSet<>();
        Set<Integer> fieldDisplayOrders = new HashSet<>();

        for (TemplateFieldEntity field : fields) {
            String fieldKey = normalizeRequired(field.getFieldKey(), "field key is required.");
            requireValidFieldKey(fieldKey);
            String fieldLabel = normalizeRequired(field.getLabel(), "field label is required.");
            String fieldType = normalizeRequired(field.getFieldType(), "field type is required.").toLowerCase();
            int displayOrder = requirePositive(field.getDisplayOrder(), "field display_order must be greater than zero.");

            if (!normalizedFieldKeys.add(fieldKey.toLowerCase())) {
                throw new IllegalArgumentException("Duplicate field keys are not allowed.");
            }
            if (RESERVED_FIELD_KEYS.contains(fieldKey.toLowerCase())) {
                throw new IllegalArgumentException("Reserved field keys are not allowed.");
            }
            if (!SUPPORTED_FIELD_TYPES.contains(fieldType)) {
                throw new IllegalArgumentException("Unsupported field type: " + fieldType);
            }
            if (!fieldDisplayOrders.add(displayOrder)) {
                throw new IllegalArgumentException("Duplicate field display_order values are not allowed.");
            }
            if (fieldLabel.isBlank()) {
                throw new IllegalArgumentException("field label is required.");
            }
        }
    }

    private void requireSlugSafeTemplateId(String templateId) {
        if (!TEMPLATE_ID_PATTERN.matcher(templateId).matches()) {
            throw new IllegalArgumentException("template_id must be slug-safe: lowercase letters, numbers, and hyphens only.");
        }
    }

    private void requireValidFieldKey(String fieldKey) {
        if (!FIELD_KEY_PATTERN.matcher(fieldKey).matches()) {
            throw new IllegalArgumentException("field key format is invalid.");
        }
    }

    private void requireText(String value, String message) {
        normalizeRequired(value, message);
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }

        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return "";
        }

        return value.trim();
    }

    private int requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }

        return value;
    }
}
