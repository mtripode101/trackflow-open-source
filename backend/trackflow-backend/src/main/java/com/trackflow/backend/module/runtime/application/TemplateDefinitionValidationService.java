package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
        validate(definition, fields, statuses, List.of());
    }

    public void validate(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        throwIfInvalid(validatePersistedTemplateResult(definition, fields, statuses, fieldOptions));
    }

    public void validateDraft(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        validateDraft(definition, fields, statuses, List.of());
    }

    public void validateDraft(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        throwIfInvalid(validateDraftResult(definition, fields, statuses, fieldOptions));
    }

    public TemplateValidationResult validateDraftResult(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        return validateDraftResult(definition, fields, statuses, List.of());
    }

    public TemplateValidationResult validateDraftResult(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        List<TemplateValidationError> errors = new ArrayList<>();

        validateCommonDefinition(definition, errors);

        if (!statuses.isEmpty() && normalizeOptional(definition.getInitialStatus()).isBlank()) {
            errors.add(error(
                    "initial_status_missing",
                    "initialStatus",
                    "Initial status is required when template statuses are supplied."
            ));
        }

        validateStatuses(statuses, normalizeOptional(definition.getInitialStatus()), false, errors);
        validateFields(fields, fieldOptions, false, errors);

        return TemplateValidationResult.fromErrors(errors);
    }

    public TemplateValidationResult validateActivationResult(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        return validateActivationResult(definition, fields, statuses, List.of());
    }

    public TemplateValidationResult validateActivationResult(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        List<TemplateValidationError> errors = new ArrayList<>();

        validateCommonDefinition(definition, errors);

        if (normalizeOptional(definition.getLifecycleStatus()).equalsIgnoreCase(TemplateLifecycleStatus.ACTIVE.value())
                || normalizeOptional(definition.getLifecycleStatus()).equalsIgnoreCase(TemplateLifecycleStatus.ARCHIVED.value())) {
            errors.add(error(
                    "lifecycle_transition_invalid",
                    "lifecycleStatus",
                    "Only draft templates can be published."
            ));
        }

        if (normalizeOptional(definition.getInitialStatus()).isBlank()) {
            errors.add(error("initial_status_missing", "initialStatus", "Initial status is required."));
        }

        validateStatuses(statuses, normalizeOptional(definition.getInitialStatus()), true, errors);
        validateFields(fields, fieldOptions, true, errors);

        return TemplateValidationResult.fromErrors(errors);
    }

    public TemplateValidationResult validatePersistedTemplateResult(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses
    ) {
        return validatePersistedTemplateResult(definition, fields, statuses, List.of());
    }

    public TemplateValidationResult validatePersistedTemplateResult(
            TemplateDefinitionEntity definition,
            List<TemplateFieldEntity> fields,
            List<TemplateStatusEntity> statuses,
            List<TemplateFieldOptionEntity> fieldOptions
    ) {
        List<TemplateValidationError> errors = new ArrayList<>();

        validateCommonDefinition(definition, errors);

        if (normalizeOptional(definition.getInitialStatus()).isBlank()) {
            errors.add(error("initial_status_missing", "initialStatus", "Initial status is required."));
        }

        validateStatuses(statuses, normalizeOptional(definition.getInitialStatus()), true, errors);
        validateFields(fields, fieldOptions, true, errors);

        return TemplateValidationResult.fromErrors(errors);
    }

    public void assertMutable(TemplateDefinitionEntity definition) {
        TemplateLifecycleStatus lifecycleStatus = TemplateLifecycleStatus.fromPersistenceValue(definition.getLifecycleStatus());

        if (!lifecycleStatus.isMutable()) {
            throw new IllegalStateException(
                    "Only draft templates are editable. Current lifecycle status: " + lifecycleStatus.value() + "."
            );
        }
    }

    private void validateCommonDefinition(TemplateDefinitionEntity definition, List<TemplateValidationError> errors) {
        if (normalizeOptional(definition.getTemplateId()).isBlank()) {
            errors.add(error("template_id_missing", "templateId", "Template ID is required."));
        } else if (!TEMPLATE_ID_PATTERN.matcher(definition.getTemplateId().trim()).matches()) {
            errors.add(error(
                    "template_id_invalid",
                    "templateId",
                    "Template ID must be slug-safe: lowercase letters, numbers, and hyphens only."
            ));
        }

        if (normalizeOptional(definition.getName()).isBlank()) {
            errors.add(error("template_name_missing", "name", "Template name is required."));
        }

        if (normalizeOptional(definition.getRecordType()).isBlank()) {
            errors.add(error("record_type_missing", "recordType", "Record type is required."));
        }

        if (!normalizeOptional(definition.getLifecycleStatus()).isBlank()) {
            try {
                TemplateLifecycleStatus.fromPersistenceValue(definition.getLifecycleStatus());
            } catch (IllegalArgumentException exception) {
                errors.add(error(
                        "lifecycle_transition_invalid",
                        "lifecycleStatus",
                        "Template lifecycle status is invalid."
                ));
            }
        }
    }

    private void validateStatuses(
            List<TemplateStatusEntity> statuses,
            String initialStatus,
            boolean requireAtLeastOneStatus,
            List<TemplateValidationError> errors
    ) {
        if (statuses.isEmpty()) {
            if (requireAtLeastOneStatus) {
                errors.add(error("missing_statuses", "statuses", "At least one status is required."));
            }
            return;
        }

        Set<String> normalizedStatuses = new HashSet<>();
        Set<Integer> statusDisplayOrders = new HashSet<>();
        boolean initialStatusExists = initialStatus.isBlank();

        for (TemplateStatusEntity status : statuses) {
            String statusValue = normalizeOptional(status.getStatusValue());
            String statusLabel = normalizeOptional(status.getLabel());
            int displayOrder = status.getDisplayOrder();

            if (statusValue.isBlank()) {
                errors.add(error("status_value_missing", "statuses", "Status value is required."));
            } else if (!normalizedStatuses.add(statusValue.toLowerCase())) {
                errors.add(error("duplicate_status_value", "statuses", "Duplicate status values are not allowed."));
            }

            if (displayOrder <= 0) {
                errors.add(error("duplicate_display_order", "statuses", "Status display order must be greater than zero."));
            } else if (!statusDisplayOrders.add(displayOrder)) {
                errors.add(error("duplicate_display_order", "statuses", "Duplicate status display order values are not allowed."));
            }

            if (statusLabel.isBlank()) {
                errors.add(error("status_label_missing", "statuses", "Status label is required."));
            }

            if (!initialStatus.isBlank() && statusValue.equalsIgnoreCase(initialStatus)) {
                initialStatusExists = true;
            }
        }

        if (!initialStatusExists) {
            errors.add(error(
                    "initial_status_not_found",
                    "initialStatus",
                    "Initial status must exist in template statuses."
            ));
        }
    }

    private void validateFields(
            List<TemplateFieldEntity> fields,
            List<TemplateFieldOptionEntity> fieldOptions,
            boolean requireAtLeastOneField,
            List<TemplateValidationError> errors
    ) {
        if (fields.isEmpty()) {
            if (requireAtLeastOneField) {
                errors.add(error("missing_fields", "fields", "At least one field is required."));
            }
            return;
        }

        Set<String> normalizedFieldKeys = new HashSet<>();
        Set<Integer> fieldDisplayOrders = new HashSet<>();
        Map<String, List<TemplateFieldOptionEntity>> optionsByFieldId = groupOptionsByFieldId(fieldOptions);

        for (TemplateFieldEntity field : fields) {
            String fieldKey = normalizeOptional(field.getFieldKey());
            String fieldLabel = normalizeOptional(field.getLabel());
            String fieldType = normalizeOptional(field.getFieldType()).toLowerCase();
            int displayOrder = field.getDisplayOrder();

            if (fieldKey.isBlank()) {
                errors.add(error("field_key_missing", "fields", "Field key is required."));
            } else {
                if (!FIELD_KEY_PATTERN.matcher(fieldKey).matches()) {
                    errors.add(error("field_key_invalid", "fields", "Field key format is invalid."));
                }
                if (!normalizedFieldKeys.add(fieldKey.toLowerCase())) {
                    errors.add(error("duplicate_field_key", "fields", "Duplicate field keys are not allowed."));
                }
                if (RESERVED_FIELD_KEYS.contains(fieldKey.toLowerCase())) {
                    errors.add(error("reserved_field_key", "fields", "Reserved field keys are not allowed."));
                }
            }

            if (fieldLabel.isBlank()) {
                errors.add(error("field_label_missing", "fields", "Field label is required."));
            }

            if (fieldType.isBlank()) {
                errors.add(error("field_type_missing", "fields", "Field type is required."));
            } else if (!SUPPORTED_FIELD_TYPES.contains(fieldType)) {
                errors.add(error("unsupported_field_type", "fields", "Unsupported field type: " + fieldType));
            }

            if (displayOrder <= 0) {
                errors.add(error("duplicate_display_order", "fields", "Field display order must be greater than zero."));
            } else if (!fieldDisplayOrders.add(displayOrder)) {
                errors.add(error("duplicate_display_order", "fields", "Duplicate field display order values are not allowed."));
            }

            validateFieldOptions(field, fieldType, optionsByFieldId.getOrDefault(field.getId(), List.of()), requireAtLeastOneField, errors);
        }
    }

    private void validateFieldOptions(
            TemplateFieldEntity field,
            String fieldType,
            List<TemplateFieldOptionEntity> options,
            boolean requireCompleteDefinition,
            List<TemplateValidationError> errors
    ) {
        if (!"select".equals(fieldType)) {
            if (!options.isEmpty()) {
                errors.add(error(
                        "field_options_not_allowed",
                        "fields",
                        "Only select fields can define static options."
                ));
            }
            return;
        }

        if (options.isEmpty()) {
            if (requireCompleteDefinition) {
                errors.add(error(
                        "missing_select_options",
                        "fields",
                        "Select fields must define at least one option."
                ));
            }
            return;
        }

        Set<String> normalizedOptionValues = new HashSet<>();
        Set<Integer> optionDisplayOrders = new HashSet<>();

        for (TemplateFieldOptionEntity option : options) {
            String optionValue = normalizeOptional(option.getOptionValue());
            String optionLabel = normalizeOptional(option.getLabel());

            if (optionValue.isBlank()) {
                errors.add(error("select_option_value_missing", "fields", "Select option value is required."));
            } else if (!normalizedOptionValues.add(optionValue.toLowerCase())) {
                errors.add(error("duplicate_select_option_value", "fields", "Duplicate select option values are not allowed."));
            }

            if (optionLabel.isBlank()) {
                errors.add(error("select_option_label_missing", "fields", "Select option label is required."));
            }

            if (option.getDisplayOrder() <= 0) {
                errors.add(error("duplicate_display_order", "fields", "Select option display order must be greater than zero."));
            } else if (!optionDisplayOrders.add(option.getDisplayOrder())) {
                errors.add(error("duplicate_display_order", "fields", "Duplicate select option display order values are not allowed."));
            }
        }
    }

    private Map<String, List<TemplateFieldOptionEntity>> groupOptionsByFieldId(List<TemplateFieldOptionEntity> fieldOptions) {
        Map<String, List<TemplateFieldOptionEntity>> optionsByFieldId = new LinkedHashMap<>();
        for (TemplateFieldOptionEntity option : fieldOptions) {
            optionsByFieldId.computeIfAbsent(option.getTemplateFieldId(), ignored -> new ArrayList<>()).add(option);
        }
        return optionsByFieldId;
    }

    private void throwIfInvalid(TemplateValidationResult result) {
        if (!result.valid()) {
            throw new IllegalArgumentException(result.errors().getFirst().message());
        }
    }

    private TemplateValidationError error(String code, String field, String message) {
        return new TemplateValidationError(code, field, message);
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return "";
        }

        return value.trim();
    }
}
