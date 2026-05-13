alter table module_runtime.records
    add column if not exists template_id varchar(64);

alter table module_runtime.records
    add column if not exists template_version integer;

update module_runtime.records
set template_id = 'job-search',
    template_version = 1
where record_type = 'application'
  and template_id is null;
