insert into module_runtime.template_definitions (
    id,
    template_id,
    template_version,
    name,
    description,
    record_type,
    initial_status,
    system_defined,
    active,
    created_at,
    updated_at
)
values (
    'tpl-project-tracker-v1',
    'project-tracker',
    1,
    'Project Tracker',
    'Track projects through planning, execution, review, and completion.',
    'project',
    'planned',
    true,
    true,
    current_timestamp,
    current_timestamp
)
on conflict do nothing;

insert into module_runtime.template_fields (
    id,
    template_definition_id,
    field_key,
    label,
    field_type,
    required,
    display_order
)
values
    ('tpl-project-tracker-v1-field-name', 'tpl-project-tracker-v1', 'name', 'Project Name', 'text', true, 1),
    ('tpl-project-tracker-v1-field-owner', 'tpl-project-tracker-v1', 'owner', 'Owner', 'text', false, 2),
    ('tpl-project-tracker-v1-field-due-date', 'tpl-project-tracker-v1', 'dueDate', 'Due Date', 'date', false, 3),
    ('tpl-project-tracker-v1-field-notes', 'tpl-project-tracker-v1', 'notes', 'Notes', 'textarea', false, 4)
on conflict do nothing;

insert into module_runtime.template_statuses (
    id,
    template_definition_id,
    status_value,
    label,
    display_order
)
values
    ('tpl-project-tracker-v1-status-planned', 'tpl-project-tracker-v1', 'planned', 'Planned', 1),
    ('tpl-project-tracker-v1-status-in-progress', 'tpl-project-tracker-v1', 'in_progress', 'In Progress', 2),
    ('tpl-project-tracker-v1-status-blocked', 'tpl-project-tracker-v1', 'blocked', 'Blocked', 3),
    ('tpl-project-tracker-v1-status-done', 'tpl-project-tracker-v1', 'done', 'Done', 4)
on conflict do nothing;
