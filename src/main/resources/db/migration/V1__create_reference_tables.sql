create table faculties
(

    id         bigint generated always as identity primary key,
    name       varchar(255) not null,
    short_name varchar(20)  not null,

    constraint uq_faculties_short_name unique (short_name)

);

create table departments
(

    id         bigint generated always as identity primary key,
    name       varchar(255) not null,
    faculty_id bigint       not null,

    constraint fk_departments_faculty foreign key (faculty_id) references faculties (id)

);

create index idx_departments_faculty on departments (faculty_id);

create table subjects
(

    id            bigint generated always as identity primary key,
    name          varchar(255) not null,
    code          varchar(50)  not null,
    department_id bigint       not null,

    constraint fk_subjects_department foreign key (department_id) references departments (id)

);

create index idx_subjects_department on subjects (department_id);

-- "group" is a reserved word in PostgreSQL, so the table for the entity Group is called student_groups.
-- The name has three digits: the first one is the year of study (1-6), the other two are the group number.
create table student_groups
(

    id         bigint generated always as identity primary key,
    name       varchar(10)  not null,
    faculty_id bigint       not null,

    constraint fk_student_groups_faculty foreign key (faculty_id) references faculties (id),

    constraint uq_student_groups_faculty_name unique (faculty_id, name)

);

create table rooms
(

    id       bigint generated always as identity primary key,
    name     varchar(50)  not null,
    building varchar(100) not null,
    capacity integer      not null,

    constraint uq_rooms_building_name unique (building, name),

    constraint ck_rooms_capacity check (capacity > 0)

);

create table time_slots
(

    id            bigint generated always as identity primary key,
    pair_number   integer  not null,
    start_time    time     not null,
    end_time      time     not null,
    break_minutes integer  not null,

    constraint uq_time_slots_pair_number unique (pair_number),

    constraint ck_time_slots_pair_number    check (pair_number > 0),
    constraint ck_time_slots_time_order     check (end_time > start_time),
    constraint ck_time_slots_break_minutes  check (break_minutes between 10 and 25)

);
