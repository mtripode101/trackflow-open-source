create table if not exists module_runtime.notes (
    id varchar(64) primary key,
    workspace_id varchar(64) not null,
    module_instance_id varchar(64) not null,
    record_id varchar(64) not null references module_runtime.records(id),
    text text not null,
    actor_id varchar(64) not null,
    created_at timestamptz not null
);
