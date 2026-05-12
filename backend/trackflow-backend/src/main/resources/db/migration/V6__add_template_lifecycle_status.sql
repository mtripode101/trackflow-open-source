alter table module_runtime.template_definitions
    add column if not exists lifecycle_status varchar(32);

update module_runtime.template_definitions
set lifecycle_status = case
    when active = true then 'active'
    else 'archived'
end
where lifecycle_status is null;

alter table module_runtime.template_definitions
    alter column lifecycle_status set default 'draft';

alter table module_runtime.template_definitions
    alter column lifecycle_status set not null;

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conname = 'chk_template_definitions_lifecycle_status'
    ) then
        alter table module_runtime.template_definitions
            add constraint chk_template_definitions_lifecycle_status
            check (lifecycle_status in ('draft', 'active', 'archived'));
    end if;
end
$$;
