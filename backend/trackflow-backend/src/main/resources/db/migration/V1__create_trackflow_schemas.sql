create schema if not exists core_platform;
create schema if not exists module_runtime;
create schema if not exists event_log;

create table if not exists module_runtime.records (
    id varchar(64) primary key,
    workspace_id varchar(64) not null,
    module_instance_id varchar(64) not null,
    record_type varchar(64) not null,
    public_id varchar(64) not null,
    title varchar(255) not null,
    deleted boolean not null default false,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    deleted_at timestamptz null
);

create table if not exists module_runtime.record_field_values (
    id varchar(64) primary key,
    record_id varchar(64) not null references module_runtime.records(id),
    field_name varchar(120) not null,
    field_value text not null,
    created_at timestamptz not null
);

create table if not exists module_runtime.record_statuses (
    id varchar(64) primary key,
    record_id varchar(64) not null references module_runtime.records(id),
    status varchar(64) not null,
    changed_at timestamptz not null,
    actor_id varchar(64) not null
);

create table if not exists module_runtime.audit_logs (
    id varchar(64) primary key,
    workspace_id varchar(64) not null,
    module_instance_id varchar(64) not null,
    record_id varchar(64) not null references module_runtime.records(id),
    action varchar(120) not null,
    actor_id varchar(64) not null,
    correlation_id varchar(64) not null,
    message text not null,
    created_at timestamptz not null
);

create table if not exists event_log.domain_events (
    event_id varchar(64) primary key,
    event_type varchar(120) not null,
    event_version integer not null,
    occurred_at timestamptz not null,
    source_service varchar(120) not null,
    workspace_id varchar(64) not null,
    module_instance_id varchar(64) not null,
    record_id varchar(64) not null,
    record_type varchar(64) not null,
    correlation_id varchar(64) not null,
    causation_id varchar(64) not null,
    template_id varchar(64) null,
    actor_id varchar(64) null,
    payload jsonb not null
);
