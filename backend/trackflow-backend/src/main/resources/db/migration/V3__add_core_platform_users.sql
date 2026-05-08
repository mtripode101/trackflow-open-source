create table if not exists core_platform.users (
    id varchar(64) primary key,
    email varchar(255) not null,
    password_hash varchar(255) not null,
    display_name varchar(255) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create unique index if not exists uk_core_platform_users_email
    on core_platform.users (email);

create table if not exists core_platform.user_runtime_contexts (
    id varchar(64) primary key,
    user_id varchar(64) not null references core_platform.users(id),
    workspace_id varchar(64) not null,
    module_instance_id varchar(64) not null,
    template_id varchar(64) not null,
    created_at timestamptz not null
);

create unique index if not exists uk_user_runtime_contexts_user_template
    on core_platform.user_runtime_contexts (user_id, template_id);
