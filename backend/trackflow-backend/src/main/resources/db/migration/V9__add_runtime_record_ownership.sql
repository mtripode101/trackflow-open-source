alter table module_runtime.records
    add column if not exists created_by varchar(64);

alter table module_runtime.records
    add column if not exists owned_by varchar(64);

update module_runtime.records
set created_by = 'runtime-system'
where created_by is null;

update module_runtime.records
set owned_by = created_by
where owned_by is null;
