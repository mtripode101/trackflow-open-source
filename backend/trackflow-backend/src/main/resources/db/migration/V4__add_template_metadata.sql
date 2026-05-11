create table if not exists module_runtime.template_definitions (
    id varchar(64) primary key,
    template_id varchar(64) not null,
    template_version integer not null,
    name varchar(128) not null,
    description text,
    record_type varchar(64) not null,
    initial_status varchar(64) not null,
    system_defined boolean not null,
    active boolean not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    constraint uq_template_definitions_template unique (template_id, template_version)
);

create table if not exists module_runtime.template_fields (
    id varchar(64) primary key,
    template_definition_id varchar(64) not null,
    field_key varchar(64) not null,
    label varchar(128) not null,
    field_type varchar(64) not null,
    required boolean not null,
    display_order integer not null,
    constraint fk_template_fields_definition
        foreign key (template_definition_id) references module_runtime.template_definitions (id),
    constraint uq_template_fields_key unique (template_definition_id, field_key)
);

create table if not exists module_runtime.template_statuses (
    id varchar(64) primary key,
    template_definition_id varchar(64) not null,
    status_value varchar(64) not null,
    label varchar(128) not null,
    display_order integer not null,
    constraint fk_template_statuses_definition
        foreign key (template_definition_id) references module_runtime.template_definitions (id),
    constraint uq_template_statuses_value unique (template_definition_id, status_value)
);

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
    'tpl-job-search-v1',
    'job-search',
    1,
    'Job Search',
    'Track job applications through statuses, notes, and timeline events.',
    'application',
    'saved',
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
    ('tpl-job-search-v1-field-company', 'tpl-job-search-v1', 'company', 'Company', 'text', true, 1),
    ('tpl-job-search-v1-field-role', 'tpl-job-search-v1', 'role', 'Role', 'text', true, 2),
    ('tpl-job-search-v1-field-joblink', 'tpl-job-search-v1', 'jobLink', 'Job Link', 'url', false, 3),
    ('tpl-job-search-v1-field-notes', 'tpl-job-search-v1', 'notes', 'Initial Notes', 'textarea', false, 4)
on conflict do nothing;

insert into module_runtime.template_statuses (
    id,
    template_definition_id,
    status_value,
    label,
    display_order
)
values
    ('tpl-job-search-v1-status-saved', 'tpl-job-search-v1', 'saved', 'Saved', 1),
    ('tpl-job-search-v1-status-applied', 'tpl-job-search-v1', 'applied', 'Applied', 2),
    ('tpl-job-search-v1-status-interview', 'tpl-job-search-v1', 'interview', 'Interview', 3),
    ('tpl-job-search-v1-status-offer', 'tpl-job-search-v1', 'offer', 'Offer', 4),
    ('tpl-job-search-v1-status-rejected', 'tpl-job-search-v1', 'rejected', 'Rejected', 5)
on conflict do nothing;
