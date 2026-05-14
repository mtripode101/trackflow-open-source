package com.trackflow.backend.module.runtime.application;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateFieldOptionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateStatusEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class TemplateDefinitionValidationServiceTest {

    private final TemplateDefinitionValidationService validationService = new TemplateDefinitionValidationService();

    @Test
    void jobSearchActiveTemplateIsValid() {
        assertThatCode(() -> validationService.validate(
                activeDefinition("tpl-job-search-v1", "job-search", "Job Search", "application", "saved"),
                List.of(
                        field("field-company", "tpl-job-search-v1", "company", "Company", "text", true, 1),
                        field("field-role", "tpl-job-search-v1", "role", "Role", "text", true, 2),
                        field("field-job-link", "tpl-job-search-v1", "jobLink", "Job Link", "url", false, 3),
                        field("field-notes", "tpl-job-search-v1", "notes", "Initial Notes", "textarea", false, 4)
                ),
                List.of(
                        status("status-saved", "tpl-job-search-v1", "saved", "Saved", 1),
                        status("status-applied", "tpl-job-search-v1", "applied", "Applied", 2),
                        status("status-interview", "tpl-job-search-v1", "interview", "Interview", 3),
                        status("status-offer", "tpl-job-search-v1", "offer", "Offer", 4),
                        status("status-rejected", "tpl-job-search-v1", "rejected", "Rejected", 5)
                ),
                List.of()
        )).doesNotThrowAnyException();
    }

    @Test
    void projectTrackerActiveTemplateIsValid() {
        assertThatCode(() -> validationService.validate(
                activeDefinition("tpl-project-tracker-v1", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(
                        field("field-name", "tpl-project-tracker-v1", "name", "Project Name", "text", true, 1),
                        field("field-owner", "tpl-project-tracker-v1", "owner", "Owner", "text", false, 2),
                        field("field-due-date", "tpl-project-tracker-v1", "dueDate", "Due Date", "date", false, 3),
                        field("field-notes", "tpl-project-tracker-v1", "notes", "Notes", "textarea", false, 4)
                ),
                List.of(
                        status("status-planned", "tpl-project-tracker-v1", "planned", "Planned", 1),
                        status("status-in-progress", "tpl-project-tracker-v1", "in_progress", "In Progress", 2),
                        status("status-blocked", "tpl-project-tracker-v1", "blocked", "Blocked", 3),
                        status("status-done", "tpl-project-tracker-v1", "done", "Done", 4)
                ),
                List.of()
        )).doesNotThrowAnyException();
    }

    @Test
    void draftValidationAllowsIncompleteMetadata() {
        assertThatCode(() -> validationService.validateDraft(
                lifecycleDefinition("tpl-draft-v1", "reading-list", "Reading List", "reading", "", "draft", false),
                List.of(),
                List.of()
        )).doesNotThrowAnyException();
    }

    @Test
    void draftValidationRejectsNonSlugSafeTemplateId() {
        assertThatThrownBy(() -> validationService.validateDraft(
                lifecycleDefinition("tpl-draft-v1", "Reading List", "Reading List", "reading", "", "draft", false),
                List.of(),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Template ID must be slug-safe: lowercase letters, numbers, and hyphens only.");
    }

    @Test
    void draftValidationRejectsInvalidFieldKeyFormat() {
        assertThatThrownBy(() -> validationService.validateDraft(
                lifecycleDefinition("tpl-draft-v1", "reading-list", "Reading List", "reading", "", "draft", false),
                List.of(field("field-1", "tpl-draft-v1", "1name", "Name", "text", true, 1)),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Field key format is invalid.");
    }

    @Test
    void activationValidationReturnsStructuredErrors() {
        TemplateValidationResult result = validationService.validateActivationResult(
                lifecycleDefinition("tpl-draft-v1", "reading-list", "Reading List", "reading", "", "draft", false),
                List.of(),
                List.of()
        );

        org.assertj.core.api.Assertions.assertThat(result.valid()).isFalse();
        org.assertj.core.api.Assertions.assertThat(result.errors())
                .extracting(TemplateValidationError::code)
                .contains("initial_status_missing", "missing_fields", "missing_statuses");
    }

    @Test
    void activationValidationRejectsInitialStatusNotFound() {
        TemplateValidationResult result = validationService.validateActivationResult(
                lifecycleDefinition("tpl-draft-v1", "reading-list", "Reading List", "reading", "missing", "draft", false),
                List.of(field("field-title", "tpl-draft-v1", "title", "Title", "text", true, 1)),
                List.of(status("status-planned", "tpl-draft-v1", "planned", "Planned", 1))
        );

        org.assertj.core.api.Assertions.assertThat(result.valid()).isFalse();
        org.assertj.core.api.Assertions.assertThat(result.errors())
                .extracting(TemplateValidationError::code)
                .contains("initial_status_not_found");
    }

    @Test
    void activationValidationRequiresSelectOptions() {
        TemplateValidationResult result = validationService.validateActivationResult(
                lifecycleDefinition("tpl-draft-v1", "travel-planner", "Travel Planner", "trip", "planning", "draft", false),
                List.of(field("field-phase", "tpl-draft-v1", "phase", "Phase", "select", true, 1)),
                List.of(status("status-planning", "tpl-draft-v1", "planning", "Planning", 1)),
                List.of()
        );

        org.assertj.core.api.Assertions.assertThat(result.valid()).isFalse();
        org.assertj.core.api.Assertions.assertThat(result.errors())
                .extracting(TemplateValidationError::code)
                .contains("missing_select_options");
    }

    @Test
    void activationValidationAcceptsValidSelectOptions() {
        assertThatCode(() -> validationService.validate(
                activeDefinition("tpl-travel-planner-v1", "travel-planner", "Travel Planner", "trip", "planning"),
                List.of(field("field-phase", "tpl-travel-planner-v1", "phase", "Phase", "select", true, 1)),
                List.of(status("status-planning", "tpl-travel-planner-v1", "planning", "Planning", 1)),
                List.of(
                        fieldOption("option-planning", "field-phase", "planning", "Planning", 1),
                        fieldOption("option-booked", "field-phase", "booked", "Booked", 2)
                )
        )).doesNotThrowAnyException();
    }

    @Test
    void activationValidationRejectsInvalidLifecycleTransition() {
        TemplateValidationResult result = validationService.validateActivationResult(
                activeDefinition("tpl-job-search-v1", "job-search", "Job Search", "application", "saved"),
                List.of(field("field-company", "tpl-job-search-v1", "company", "Company", "text", true, 1)),
                List.of(status("status-saved", "tpl-job-search-v1", "saved", "Saved", 1))
        );

        org.assertj.core.api.Assertions.assertThat(result.valid()).isFalse();
        org.assertj.core.api.Assertions.assertThat(result.errors())
                .extracting(TemplateValidationError::code)
                .contains("lifecycle_transition_invalid");
    }

    @Test
    void rejectsInvalidInitialStatus() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "missing"),
                List.of(field("field-name", "tpl-001", "name", "Project Name", "text", true, 1)),
                List.of(status("status-planned", "tpl-001", "planned", "Planned", 1)),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Initial status must exist in template statuses.");
    }

    @Test
    void rejectsDuplicateFieldKeys() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(
                        field("field-name-1", "tpl-001", "name", "Project Name", "text", true, 1),
                        field("field-name-2", "tpl-001", "name", "Name Again", "text", false, 2)
                ),
                List.of(status("status-planned", "tpl-001", "planned", "Planned", 1)),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Duplicate field keys are not allowed.");
    }

    @Test
    void rejectsDuplicateStatusValues() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(field("field-name", "tpl-001", "name", "Project Name", "text", true, 1)),
                List.of(
                        status("status-1", "tpl-001", "planned", "Planned", 1),
                        status("status-2", "tpl-001", "planned", "Planned Again", 2)
                ),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Duplicate status values are not allowed.");
    }

    @Test
    void rejectsUnsupportedFieldType() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(field("field-name", "tpl-001", "name", "Project Name", "formula", true, 1)),
                List.of(status("status-planned", "tpl-001", "planned", "Planned", 1)),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported field type: formula");
    }

    @Test
    void rejectsReservedFieldKeys() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(field("field-status", "tpl-001", "status", "Status", "text", true, 1)),
                List.of(status("status-planned", "tpl-001", "planned", "Planned", 1)),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Reserved field keys are not allowed.");
    }

    @Test
    void rejectsDuplicateFieldDisplayOrder() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(
                        field("field-name", "tpl-001", "name", "Project Name", "text", true, 1),
                        field("field-owner", "tpl-001", "owner", "Owner", "text", false, 1)
                ),
                List.of(status("status-planned", "tpl-001", "planned", "Planned", 1)),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Duplicate field display order values are not allowed.");
    }

    @Test
    void rejectsDuplicateStatusDisplayOrder() {
        assertThatThrownBy(() -> validationService.validate(
                activeDefinition("tpl-001", "project-tracker", "Project Tracker", "project", "planned"),
                List.of(field("field-name", "tpl-001", "name", "Project Name", "text", true, 1)),
                List.of(
                        status("status-1", "tpl-001", "planned", "Planned", 1),
                        status("status-2", "tpl-001", "blocked", "Blocked", 1)
                ),
                List.of()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Duplicate status display order values are not allowed.");
    }

    @Test
    void activeTemplateIsImmutable() {
        assertThatThrownBy(() -> validationService.assertMutable(
                activeDefinition("tpl-job-search-v1", "job-search", "Job Search", "application", "saved")
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only draft templates are editable. Current lifecycle status: active.");
    }

    @Test
    void archivedTemplateIsImmutable() {
        assertThatThrownBy(() -> validationService.assertMutable(
                lifecycleDefinition("tpl-archived-v1", "archived-template", "Archived Template", "application", "saved", "archived", false)
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only draft templates are editable. Current lifecycle status: archived.");
    }

    private TemplateDefinitionEntity activeDefinition(
            String id,
            String templateId,
            String name,
            String recordType,
            String initialStatus
    ) {
        return lifecycleDefinition(id, templateId, name, recordType, initialStatus, "active", true);
    }

    private TemplateDefinitionEntity lifecycleDefinition(
            String id,
            String templateId,
            String name,
            String recordType,
            String initialStatus,
            String lifecycleStatus,
            boolean active
    ) {
        return new TemplateDefinitionEntity(
                id,
                templateId,
                1,
                name,
                "template description",
                recordType,
                initialStatus,
                true,
                active,
                lifecycleStatus,
                LocalDateTime.parse("2026-05-11T10:15:00"),
                LocalDateTime.parse("2026-05-11T10:15:00")
        );
    }

    private TemplateFieldEntity field(
            String id,
            String templateDefinitionId,
            String key,
            String label,
            String type,
            boolean required,
            int displayOrder
    ) {
        return new TemplateFieldEntity(id, templateDefinitionId, key, label, type, required, displayOrder);
    }

    private TemplateStatusEntity status(
            String id,
            String templateDefinitionId,
            String value,
            String label,
            int displayOrder
    ) {
        return new TemplateStatusEntity(id, templateDefinitionId, value, label, displayOrder);
    }

    private TemplateFieldOptionEntity fieldOption(
            String id,
            String templateFieldId,
            String value,
            String label,
            int displayOrder
    ) {
        return new TemplateFieldOptionEntity(id, templateFieldId, value, label, displayOrder);
    }
}
