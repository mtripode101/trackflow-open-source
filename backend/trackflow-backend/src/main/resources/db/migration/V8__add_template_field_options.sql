create table if not exists module_runtime.template_field_options (
    id varchar(64) primary key,
    template_field_id varchar(64) not null,
    option_value varchar(128) not null,
    label varchar(128) not null,
    display_order integer not null,
    constraint fk_template_field_options_field
        foreign key (template_field_id) references module_runtime.template_fields (id),
    constraint uq_template_field_options_value unique (template_field_id, option_value),
    constraint uq_template_field_options_display_order unique (template_field_id, display_order)
);
